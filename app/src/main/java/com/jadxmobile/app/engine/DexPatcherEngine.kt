package com.jadxmobile.app.engine

import android.content.Context
import com.android.apksig.ApkSigner
import com.android.tools.smali.baksmali.Baksmali
import com.android.tools.smali.baksmali.BaksmaliOptions
import com.android.tools.smali.dexlib2.DexFileFactory
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.writer.io.FileDataStore
import com.android.tools.smali.dexlib2.writer.pool.DexPool
import com.android.tools.smali.smali.Smali
import com.android.tools.smali.smali.SmaliOptions
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.KeyStore
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

object DexPatcherEngine {

    fun extractSmali(apkFile: File, classDescriptor: String, outDir: File): Int {
        outDir.mkdirs()
        val opcodes = Opcodes.getDefault()
        val container = DexFileFactory.loadDexContainer(apkFile, opcodes)
        val innerPrefix = if (classDescriptor.endsWith(";")) {
            classDescriptor.dropLast(1) + "$"
        } else {
            "$classDescriptor$"
        }

        var extracted = 0
        for (dexName in container.dexEntryNames) {
            val entry = container.getEntry(dexName) ?: continue
            val dex = entry.dexFile
            val matched = dex.classes
                .map { it.type }
                .filter { it == classDescriptor || it.startsWith(innerPrefix) }

            if (matched.isNotEmpty()) {
                val opts = BaksmaliOptions().apply {
                    apiLevel = dex.opcodes.api
                }
                if (!Baksmali.disassembleDexFile(dex, outDir, 2, opts, matched)) {
                    throw IOException("Baksmali failed for $classDescriptor")
                }
                extracted += matched.size
            }
        }
        if (extracted == 0) {
            throw IOException("Class $classDescriptor not found in ${apkFile.name}")
        }
        return extracted
    }

    fun compileSmali(smaliDir: File, outDex: File) {
        val opts = SmaliOptions().apply {
            outputDexFile = outDex.absolutePath
            apiLevel = 26
            jobs = 2
        }
        if (!Smali.assemble(opts, smaliDir.absolutePath)) {
            throw IOException("Smali compilation failed. Check .smali syntax.")
        }
    }

    fun rebuildAndSignApk(
        context: Context,
        origApk: File,
        projectDir: File,
        modifiedFiles: List<String>,
        outputSignedApk: File,
        onLog: (String, Int?) -> Unit
    ) {
        val workDir = File(projectDir, ".rebuild_tmp").apply {
            deleteRecursively()
            mkdirs()
        }
        try {
            val smaliRoot = File(projectDir, "smali")
            val allModified = linkedSetOf<String>()
            allModified.addAll(modifiedFiles)
            if (smaliRoot.isDirectory) {
                smaliRoot.walkTopDown()
                    .filter { it.isFile && it.extension.equals("smali", ignoreCase = true) }
                    .forEach { f ->
                        val rel = f.relativeTo(projectDir).path.replace('\\', '/')
                        allModified.add(rel)
                    }
            }

            val smaliFiles = allModified
                .filter { it.startsWith("smali/") && it.endsWith(".smali") }
                .map { File(projectDir, it) }
                .filter { it.isFile }

            val assetFiles = allModified
                .filter {
                    (it.startsWith("resources/assets/") ||
                        it.startsWith("resources/lib/") ||
                        it.startsWith("resources/kotlin/")) &&
                        File(projectDir, it).isFile
                }

            val javaFiles = allModified
                .filter { it.startsWith("sources/") && it.endsWith(".java") && File(projectDir, it).isFile }

            if (javaFiles.isNotEmpty()) {
                onLog(
                    "Note: ${javaFiles.size} .java file(s) modified. On-device ART rebuilds .smali & assets directly; use the Smali button on any Java class for 100% reliable bytecode patching.",
                    null
                )
            }

            onLog("Source APK: ${origApk.name}", 12)
            val patchDexes = mutableListOf<File>()

            if (smaliFiles.isNotEmpty()) {
                onLog("Compiling ${smaliFiles.size} .smali file(s)...", 30)
                val smaliStage = File(workDir, "smali_stage").apply { mkdirs() }
                for (sf in smaliFiles) {
                    val rel = sf.relativeTo(smaliRoot)
                    val dst = File(smaliStage, rel.path)
                    dst.parentFile?.mkdirs()
                    sf.copyTo(dst, overwrite = true)
                }
                val smaliDex = File(workDir, "smali_patch.dex")
                compileSmali(smaliStage, smaliDex)
                patchDexes.add(smaliDex)
                onLog("Smali compiled to DEX successfully", 48)
            } else {
                onLog("No modified .smali files; repacking & re-signing APK copy.", 48)
            }

            val assetMap = assetFiles.associate { rel ->
                rel.removePrefix("resources/") to File(projectDir, rel).readBytes()
            }

            val mergedApk = File(workDir, "merged.apk")
            onLog("Merging DEX patches & assets into APK...", 65)
            mergeDexAndAssets(origApk, mergedApk, patchDexes, assetMap, onLog)

            onLog("Signing APK (v1 + v2 + v3)...", 85)
            outputSignedApk.parentFile?.mkdirs()
            signApk(context, mergedApk, outputSignedApk)
            onLog("Signed APK ready: ${outputSignedApk.name}", 100)
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun mergeDexAndAssets(
        origApk: File,
        outApk: File,
        patchDexFiles: List<File>,
        assetPatches: Map<String, ByteArray>,
        onLog: (String, Int?) -> Unit
    ) {
        val defaultOpcodes = Opcodes.getDefault()
        val patchClasses = mutableMapOf<String, ClassDef>()
        for (pf in patchDexFiles) {
            if (!pf.isFile) continue
            val pDex = DexFileFactory.loadDexFile(pf, defaultOpcodes)
            for (cd in pDex.classes) {
                patchClasses[cd.type] = cd
            }
        }

        val replacedDexEntries = mutableMapOf<String, ByteArray>()
        val appliedDescriptors = mutableSetOf<String>()

        if (patchClasses.isNotEmpty()) {
            val container = DexFileFactory.loadDexContainer(origApk, defaultOpcodes)
            val dexNames = container.dexEntryNames.toList()
            for (dexName in dexNames) {
                val entry = container.getEntry(dexName) ?: continue
                val dex = entry.dexFile
                val hasMatch = dex.classes.any { patchClasses.containsKey(it.type) }
                if (!hasMatch) continue

                val pool = DexPool(dex.opcodes)
                for (cd in dex.classes) {
                    val repl = patchClasses[cd.type]
                    if (repl != null) {
                        pool.internClass(repl)
                        appliedDescriptors.add(cd.type)
                    } else {
                        pool.internClass(cd)
                    }
                }
                val tmpDex = File.createTempFile("patched_", ".dex")
                try {
                    pool.writeTo(FileDataStore(tmpDex))
                    replacedDexEntries[dexName] = tmpDex.readBytes()
                } finally {
                    tmpDex.delete()
                }
                onLog("Patched DEX entry: $dexName", null)
            }

            val remaining = patchClasses.entries
                .filter { !appliedDescriptors.contains(it.key) }
                .map { it.value }
            if (remaining.isNotEmpty()) {
                var nextIdx = dexNames.size + 1
                var newDexName = "classes$nextIdx.dex"
                while (dexNames.contains(newDexName)) {
                    nextIdx++
                    newDexName = "classes$nextIdx.dex"
                }
                val pool = DexPool(Opcodes.forApi(26))
                for (cd in remaining) {
                    pool.internClass(cd)
                }
                val tmpDex = File.createTempFile("extra_", ".dex")
                try {
                    pool.writeTo(FileDataStore(tmpDex))
                    replacedDexEntries[newDexName] = tmpDex.readBytes()
                } finally {
                    tmpDex.delete()
                }
                onLog("Added DEX entry: $newDexName (${remaining.size} classes)", null)
            }
        }

        val written = mutableSetOf<String>()
        ZipFile(origApk).use { zf ->
            ZipOutputStream(BufferedOutputStream(FileOutputStream(outApk))).use { zos ->
                val entries = zf.entries()
                val buf = ByteArray(32768)
                while (entries.hasMoreElements()) {
                    val ze = entries.nextElement()
                    val name = ze.name
                    if (isSignatureEntry(name)) continue

                    val replDex = replacedDexEntries[name]
                    if (replDex != null) {
                        writeDeflatedEntry(zos, name, replDex)
                        written.add(name)
                        continue
                    }

                    val replAsset = assetPatches[name]
                    if (replAsset != null) {
                        writeDeflatedEntry(zos, name, replAsset)
                        written.add(name)
                        continue
                    }

                    if (ze.method == ZipEntry.STORED) {
                        val raw = zf.getInputStream(ze).use { it.readBytes() }
                        val outEntry = ZipEntry(name).apply {
                            method = ZipEntry.STORED
                            size = raw.size.toLong()
                            compressedSize = raw.size.toLong()
                            val crc = CRC32().apply { update(raw) }
                            setCrc(crc.value)
                        }
                        zos.putNextEntry(outEntry)
                        zos.write(raw)
                        zos.closeEntry()
                    } else {
                        val outEntry = ZipEntry(name).apply { method = ZipEntry.DEFLATED }
                        zos.putNextEntry(outEntry)
                        zf.getInputStream(ze).use { input ->
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                zos.write(buf, 0, n)
                            }
                        }
                        zos.closeEntry()
                    }
                    written.add(name)
                }

                for ((name, bytes) in replacedDexEntries) {
                    if (!written.contains(name)) {
                        writeDeflatedEntry(zos, name, bytes)
                        written.add(name)
                    }
                }
                for ((name, bytes) in assetPatches) {
                    if (!written.contains(name)) {
                        writeDeflatedEntry(zos, name, bytes)
                        written.add(name)
                    }
                }
            }
        }
    }

    private fun writeDeflatedEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        val outEntry = ZipEntry(name).apply { method = ZipEntry.DEFLATED }
        zos.putNextEntry(outEntry)
        zos.write(data)
        zos.closeEntry()
    }

    private fun signApk(context: Context, inputApk: File, outputApk: File) {
        val ks = KeyStore.getInstance("PKCS12")
        context.assets.open("rebuild_debug.p12").use { stream ->
            ks.load(stream, "jadxpatch".toCharArray())
        }
        val key = ks.getKey("jadxpatch", "jadxpatch".toCharArray()) as PrivateKey
        val cert = ks.getCertificate("jadxpatch") as X509Certificate
        val signerConfig = ApkSigner.SignerConfig.Builder(
            "jadxpatch",
            key,
            listOf(cert)
        ).build()

        ApkSigner.Builder(listOf(signerConfig))
            .setInputApk(inputApk)
            .setOutputApk(outputApk)
            .setV1SigningEnabled(true)
            .setV2SigningEnabled(true)
            .setV3SigningEnabled(true)
            .setMinSdkVersion(26)
            .build()
            .sign()
    }

    private fun isSignatureEntry(name: String): Boolean {
        if (!name.startsWith("META-INF/")) return false
        val upper = name.uppercase()
        return upper == "META-INF/MANIFEST.MF" ||
            upper.endsWith(".SF") ||
            upper.endsWith(".RSA") ||
            upper.endsWith(".DSA") ||
            upper.endsWith(".EC")
    }
}
