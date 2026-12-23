package com.jadxmobile.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import com.jadxmobile.app.engine.DexPatcherEngine
import com.jadxmobile.app.engine.JadxEngine
import com.jadxmobile.app.model.BrowseItem
import com.jadxmobile.app.model.FileContent
import com.jadxmobile.app.model.InstalledAppInfo
import com.jadxmobile.app.model.ProjectInfo
import com.jadxmobile.app.model.SearchHit
import com.jadxmobile.app.model.SearchMode
import com.jadxmobile.app.model.SearchResultBundle
import com.jadxmobile.app.model.TreeNode
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.LinkedList
import java.util.Locale
import java.util.regex.Pattern
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ProjectRepository(private val context: Context) {

    val projectsDir: File = File(context.filesDir, "projects").apply { mkdirs() }
    val uploadsDir: File = File(context.filesDir, "uploads").apply { mkdirs() }

    fun getDefaultBrowsePath(): String {
        val dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return if (dl != null && dl.exists() && dl.canRead()) {
            dl.absolutePath
        } else {
            context.filesDir.absolutePath
        }
    }

    fun getProjectDir(projectId: String): File = resolveInside(projectsDir, projectId)

    fun listProjects(): List<ProjectInfo> {
        val dirs = projectsDir.listFiles()?.filter { it.isDirectory } ?: return emptyList()
        return dirs.sortedByDescending { it.lastModified() }.map { dir ->
            readProjectMeta(dir)
        }
    }

    fun readProjectMeta(projectDir: File): ProjectInfo {
        val metaFile = File(projectDir, "project.json")
        if (metaFile.isFile) {
            runCatching {
                val obj = JSONObject(metaFile.readText(StandardCharsets.UTF_8))
                val mods = mutableListOf<String>()
                val arr = obj.optJSONArray("modified_files")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i)
                        if (s.isNotEmpty()) mods.add(s)
                    }
                }
                return ProjectInfo(
                    id = projectDir.name,
                    name = obj.optString("name", projectDir.name),
                    sourcePath = obj.optString("source_path", ""),
                    createdAt = obj.optLong("created_at", projectDir.lastModified() / 1000L),
                    elapsedSec = obj.optDouble("elapsed_sec", 0.0),
                    errorsCount = obj.optInt("errors_count", 0),
                    warnsCount = obj.optInt("warns_count", 0),
                    sourceFiles = obj.optInt("source_files", 0),
                    resourceFiles = obj.optInt("resource_files", 0),
                    sizeBytes = obj.optLong("size_bytes", 0L),
                    manifestPath = if (obj.isNull("manifest_path")) null else obj.optString("manifest_path", null),
                    modifiedFiles = mods
                )
            }
        }
        return ProjectInfo(
            id = projectDir.name,
            name = projectDir.name,
            createdAt = projectDir.lastModified() / 1000L
        )
    }

    fun writeProjectMeta(projectDir: File, info: ProjectInfo) {
        val obj = JSONObject().apply {
            put("id", info.id)
            put("name", info.name)
            put("source_path", info.sourcePath)
            put("created_at", info.createdAt)
            put("elapsed_sec", info.elapsedSec)
            put("errors_count", info.errorsCount)
            put("warns_count", info.warnsCount)
            put("source_files", info.sourceFiles)
            put("resource_files", info.resourceFiles)
            put("size_bytes", info.sizeBytes)
            put("manifest_path", info.manifestPath ?: JSONObject.NULL)
            put("modified_files", JSONArray(info.modifiedFiles))
        }
        File(projectDir, "project.json").writeText(obj.toString(2), StandardCharsets.UTF_8)
    }

    fun deleteProject(projectId: String): Boolean {
        val dir = resolveInside(projectsDir, projectId)
        return dir.isDirectory && dir.deleteRecursively()
    }

    fun buildTreeNodes(projectId: String, relPath: String, collapsePackages: Boolean): List<TreeNode> {
        val projectDir = resolveInside(projectsDir, projectId)
        val target = resolveInside(projectDir, relPath)
        if (!target.isDirectory) return emptyList()
        val children = target.listFiles() ?: return emptyList()

        val rootCanon = projectDir.canonicalPath
        val isRoot = target.canonicalPath == rootCanon
        val isInSources = relPath == "sources" || relPath.startsWith("sources/")

        val dirs = mutableListOf<TreeNode>()
        val files = mutableListOf<TreeNode>()

        for (entry in children) {
            if (isRoot && entry.name == "project.json") continue
            if (isRoot && entry.name == "rebuilt") continue
            if (entry.name == ".rebuild_tmp") continue

            if (entry.isDirectory) {
                var cur = entry
                val parts = mutableListOf(entry.name)
                if (collapsePackages && isInSources) {
                    while (true) {
                        val sub = cur.listFiles()
                        if (sub != null && sub.size == 1 && sub[0].isDirectory) {
                            cur = sub[0]
                            parts.add(cur.name)
                        } else {
                            break
                        }
                    }
                }
                val nodeRel = relativeTo(rootCanon, cur)
                val displayName = if (isInSources && parts.size > 1) {
                    parts.joinToString(".")
                } else {
                    parts.joinToString("/")
                }
                dirs.add(TreeNode(name = displayName, path = nodeRel, isDirectory = true))
            } else if (entry.isFile) {
                val nodeRel = relativeTo(rootCanon, entry)
                files.add(
                    TreeNode(
                        name = entry.name,
                        path = nodeRel,
                        isDirectory = false,
                        sizeBytes = entry.length(),
                        extension = getExt(entry.name)
                    )
                )
            }
        }

        dirs.sortBy { it.name.lowercase(Locale.ROOT) }
        files.sortBy { it.name.lowercase(Locale.ROOT) }
        return dirs + files
    }

    fun readFileContent(projectId: String, relPath: String): FileContent {
        val projectDir = resolveInside(projectsDir, projectId)
        val file = resolveInside(projectDir, relPath)
        if (!file.isFile) throw IOException("File not found: $relPath")

        val ext = getExt(file.name)
        val size = file.length()
        if (IMAGE_EXTS.contains(ext)) {
            return FileContent.Image(
                path = relPath,
                name = file.name,
                sizeBytes = size,
                absolutePath = file.absolutePath
            )
        }

        val maxBytes = 2 * 1024 * 1024
        val truncated = size > maxBytes
        val chunk = readHead(file, maxBytes)
        val checkLen = minOf(chunk.size, 4096)
        val isBinary = (0 until checkLen).any { chunk[it].toInt() == 0 }
        if (isBinary) {
            return FileContent.Binary(
                path = relPath,
                name = file.name,
                sizeBytes = size,
                absolutePath = file.absolutePath
            )
        }

        return FileContent.Text(
            path = relPath,
            name = file.name,
            extension = ext,
            sizeBytes = size,
            truncated = truncated,
            content = String(chunk, StandardCharsets.UTF_8)
        )
    }

    fun saveFileContent(projectId: String, relPath: String, content: String): ProjectInfo {
        val projectDir = resolveInside(projectsDir, projectId)
        val file = resolveInside(projectDir, relPath)
        file.parentFile?.mkdirs()
        file.writeText(content, StandardCharsets.UTF_8)

        val current = readProjectMeta(projectDir)
        val updatedMods = if (current.modifiedFiles.contains(relPath)) {
            current.modifiedFiles
        } else {
            current.modifiedFiles + relPath
        }
        val updated = current.copy(modifiedFiles = updatedMods)
        writeProjectMeta(projectDir, updated)
        return updated
    }

    fun extractSmaliForJava(projectId: String, javaRelPath: String): String {
        if (!javaRelPath.startsWith("sources/") || !javaRelPath.endsWith(".java")) {
            throw IllegalArgumentException("Select a .java file under sources/")
        }
        val projectDir = resolveInside(projectsDir, projectId)
        val meta = readProjectMeta(projectDir)
        val origApk = File(meta.sourcePath)
        if (!origApk.isFile) {
            throw IOException("Source APK not found: ${meta.sourcePath}")
        }
        val clsRel = javaRelPath.removePrefix("sources/").removeSuffix(".java")
        val descriptor = "L$clsRel;"
        val smaliOut = File(projectDir, "smali")
        DexPatcherEngine.extractSmali(origApk, descriptor, smaliOut)
        return "smali/$clsRel.smali"
    }

    fun searchProject(
        projectId: String,
        query: String,
        mode: SearchMode,
        useRegex: Boolean,
        caseSensitive: Boolean,
        limit: Int = 150
    ): SearchResultBundle {
        if (query.isBlank()) return SearchResultBundle()
        val projectDir = resolveInside(projectsDir, projectId)
        if (!projectDir.isDirectory) return SearchResultBundle(error = "Project not found")

        val pattern = try {
            val flags = if (caseSensitive) 0 else (Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)
            Pattern.compile(if (useRegex) query else Pattern.quote(query), flags)
        } catch (e: Exception) {
            return SearchResultBundle(error = "Regex error: ${e.message}")
        }

        val rootCanon = projectDir.canonicalPath
        val srcDir = File(projectDir, "sources")
        val resDir = File(projectDir, "resources")
        val smaliDir = File(projectDir, "smali")
        val roots = when (mode) {
            SearchMode.CODE -> listOfNotNull(
                srcDir.takeIf { it.isDirectory },
                smaliDir.takeIf { it.isDirectory }
            )
            SearchMode.RESOURCES -> listOfNotNull(resDir.takeIf { it.isDirectory })
            SearchMode.CLASS, SearchMode.ALL -> listOfNotNull(
                srcDir.takeIf { it.isDirectory },
                resDir.takeIf { it.isDirectory },
                smaliDir.takeIf { it.isDirectory }
            )
        }
        if (roots.isEmpty()) return SearchResultBundle()

        val hits = mutableListOf<SearchHit>()
        val stack = LinkedList<File>(roots)
        while (stack.isNotEmpty()) {
            val cur = stack.pop()
            val list = cur.listFiles() ?: continue
            for (f in list) {
                if (f.isDirectory) {
                    stack.push(f)
                } else if (f.isFile) {
                    val rel = relativeTo(rootCanon, f)
                    if (mode == SearchMode.CLASS) {
                        if (pattern.matcher(rel).find()) {
                            hits.add(SearchHit(rel, f.name, 1, rel))
                            if (hits.size >= limit) return SearchResultBundle(hits, truncated = true)
                        }
                    } else {
                        if (!TEXT_EXTS.contains(getExt(f.name)) || f.length() > 2 * 1024 * 1024) {
                            continue
                        }
                        runCatching {
                            f.bufferedReader(StandardCharsets.UTF_8).use { reader ->
                                var lineNo = 0
                                while (true) {
                                    val line = reader.readLine() ?: break
                                    lineNo++
                                    if (pattern.matcher(line).find()) {
                                        val snip = line.trim().take(220)
                                        hits.add(SearchHit(rel, f.name, lineNo, snip))
                                        if (hits.size >= limit) {
                                            return SearchResultBundle(hits, truncated = true)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return SearchResultBundle(hits, truncated = false)
    }

    fun listInstalledApps(includeSystem: Boolean): List<InstalledAppInfo> {
        val pm = context.packageManager
        val seenPackages = HashSet<String>()
        val appInfos = mutableListOf<ApplicationInfo>()

        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        for (ri in resolved) {
            val ai = ri.activityInfo?.applicationInfo ?: continue
            if (seenPackages.add(ai.packageName)) {
                appInfos.add(ai)
            }
        }

        // Also include installed packages visible to us
        runCatching {
            val installed = pm.getInstalledApplications(0)
            for (ai in installed) {
                if (seenPackages.add(ai.packageName)) {
                    appInfos.add(ai)
                }
            }
        }

        val items = mutableListOf<InstalledAppInfo>()
        for (ai in appInfos) {
            val isSys = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSys && !includeSystem) continue
            val srcPath = ai.sourceDir ?: continue
            val apk = File(srcPath)
            if (!apk.isFile || !apk.canRead()) continue
            val label = pm.getApplicationLabel(ai)?.toString() ?: ai.packageName
            items.add(
                InstalledAppInfo(
                    label = label,
                    packageName = ai.packageName,
                    apkPath = srcPath,
                    sizeBytes = apk.length(),
                    isSystem = isSys
                )
            )
        }
        return items.sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    fun browseDirectory(rawDir: String): Triple<String, String?, Result<List<BrowseItem>>> {
        var target = File(rawDir)
        if (!target.exists() || !target.isDirectory) {
            target = context.filesDir
        }
        val entries = target.listFiles()
            ?: return Triple(
                target.absolutePath,
                target.parentFile?.absolutePath,
                Result.failure(SecurityException("No read access to ${target.absolutePath}"))
            )

        val dirs = mutableListOf<BrowseItem>()
        val files = mutableListOf<BrowseItem>()
        for (f in entries) {
            if (f.isDirectory) {
                dirs.add(BrowseItem(name = f.name, path = f.absolutePath, isDirectory = true))
            } else if (f.isFile && ALLOWED_INPUT_EXTS.contains(getExt(f.name))) {
                files.add(
                    BrowseItem(
                        name = f.name,
                        path = f.absolutePath,
                        isDirectory = false,
                        sizeBytes = f.length(),
                        modifiedEpochSec = f.lastModified() / 1000L
                    )
                )
            }
        }
        dirs.sortBy { it.name.lowercase(Locale.ROOT) }
        files.sortByDescending { it.modifiedEpochSec }
        return Triple(target.absolutePath, target.parentFile?.absolutePath, Result.success(dirs + files))
    }

    fun copyUriToUploads(uri: Uri): Pair<File, String> {
        val displayName = queryUriFileName(uri) ?: "imported.apk"
        val cleanName = displayName.replace(Regex("[^a-zA-Z0-9._-]+"), "_").ifBlank { "imported.apk" }
        val dest = File(uploadsDir, "${System.currentTimeMillis() / 1000L}_$cleanName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output ->
                input.copyTo(output, bufferSize = 32768)
            }
        } ?: throw IOException("Cannot open selected file")
        return dest to displayName
    }

    fun exportProjectToOutputStream(projectId: String, outputStream: OutputStream) {
        val pdir = resolveInside(projectsDir, projectId)
        if (!pdir.isDirectory) throw IOException("Project not found")
        val rootCanon = pdir.canonicalPath
        ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
            val q = LinkedList<File>().apply { add(pdir) }
            val buf = ByteArray(16384)
            while (q.isNotEmpty()) {
                val list = q.poll()?.listFiles() ?: continue
                for (f in list) {
                    if (f.name == ".rebuild_tmp") continue
                    if (f.isDirectory) {
                        q.add(f)
                    } else if (f.isFile) {
                        val entryName = relativeTo(rootCanon, f)
                        zos.putNextEntry(ZipEntry(entryName))
                        FileInputStream(f).use { fis ->
                            while (true) {
                                val n = fis.read(buf)
                                if (n <= 0) break
                                zos.write(buf, 0, n)
                            }
                        }
                        zos.closeEntry()
                    }
                }
            }
        }
    }

    fun copyFileToUri(sourceFile: File, destUri: Uri) {
        context.contentResolver.openOutputStream(destUri)?.use { out ->
            FileInputStream(sourceFile).use { input ->
                input.copyTo(out, bufferSize = 32768)
            }
        } ?: throw IOException("Unable to write to destination")
    }

    fun computeDirStats(projectDir: File): DirStats {
        var srcCount = 0
        var resCount = 0
        var totalBytes = 0L

        fun walk(dir: File, isSrc: Boolean) {
            if (!dir.isDirectory) return
            val q = LinkedList<File>().apply { add(dir) }
            while (q.isNotEmpty()) {
                val items = q.poll()?.listFiles() ?: continue
                for (f in items) {
                    if (f.isDirectory) {
                        q.add(f)
                    } else if (f.isFile) {
                        if (isSrc) srcCount++ else resCount++
                        totalBytes += f.length()
                    }
                }
            }
        }
        walk(File(projectDir, "sources"), true)
        walk(File(projectDir, "resources"), false)

        val manifest = when {
            File(projectDir, "resources/AndroidManifest.xml").isFile -> "resources/AndroidManifest.xml"
            File(projectDir, "AndroidManifest.xml").isFile -> "AndroidManifest.xml"
            else -> null
        }
        return DirStats(srcCount, resCount, totalBytes, manifest)
    }

    fun safeSlug(name: String): String {
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        var slug = stem.replace(Regex("[^a-zA-Z0-9._-]+"), "_")
            .replace(Regex("^[._-]+|[._-]+$"), "")
        if (slug.isEmpty()) slug = "app"
        if (slug.length > 48) slug = slug.substring(0, 48)
        return "${slug}_${System.currentTimeMillis() / 1000L}"
    }

    fun isTermuxInstalled(): Boolean = runCatching {
        context.packageManager.getPackageInfo("com.termux", 0)
        true
    }.getOrDefault(false)

    fun probeTermuxServer(port: Int = 8765): Boolean = runCatching {
        val conn = (URL("http://127.0.0.1:$port/api/status").openConnection() as HttpURLConnection).apply {
            connectTimeout = 900
            readTimeout = 1500
            requestMethod = "GET"
        }
        val code = conn.responseCode
        conn.disconnect()
        code == 200
    }.getOrDefault(false)

    fun readCrashSnippet(): String = JadxEngine.readLastCrashSnippet(context)

    private fun queryUriFileName(uri: Uri): String? {
        if (uri.scheme == "content") {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx)
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun resolveInside(root: File, rel: String): File {
        val rootCanon = root.canonicalFile
        val clean = rel.trimStart('/')
        val target = if (clean.isEmpty()) rootCanon else File(rootCanon, clean).canonicalFile
        val rPath = rootCanon.path
        val tPath = target.path
        if (tPath != rPath && !tPath.startsWith(rPath + File.separator)) {
            throw SecurityException("Path escapes root directory")
        }
        return target
    }

    private fun relativeTo(rootCanon: String, f: File): String {
        val c = f.canonicalPath
        if (c == rootCanon) return ""
        if (c.startsWith(rootCanon + File.separator)) {
            return c.substring(rootCanon.length + 1).replace('\\', '/')
        }
        return f.name
    }

    private fun readHead(file: File, maxBytes: Int): ByteArray {
        val len = minOf(file.length(), maxBytes.toLong()).toInt()
        val buf = ByteArray(len)
        FileInputStream(file).use { fis ->
            var off = 0
            while (off < len) {
                val n = fis.read(buf, off, len - off)
                if (n <= 0) break
                off += n
            }
            return if (off == len) buf else buf.copyOf(off)
        }
    }

    private fun getExt(name: String): String {
        val dot = name.lastIndexOf('.')
        return if (dot >= 0) name.substring(dot).lowercase(Locale.ROOT) else ""
    }

    data class DirStats(
        val sourceFiles: Int,
        val resourceFiles: Int,
        val sizeBytes: Long,
        val manifestPath: String?
    )

    companion object {
        val ALLOWED_INPUT_EXTS = setOf(
            ".apk", ".dex", ".jar", ".class", ".smali", ".zip", ".aar", ".arsc", ".aab", ".xapk", ".apkm"
        )
        val IMAGE_EXTS = setOf(".png", ".jpg", ".jpeg", ".gif", ".webp", ".svg", ".ico", ".bmp")
        val TEXT_EXTS = setOf(
            ".java", ".kt", ".xml", ".json", ".txt", ".smali", ".properties",
            ".gradle", ".yml", ".yaml", ".md", ".html", ".css", ".js", ".c", ".cpp", ".h",
            ".mf", ".pro", ".cfg", ".conf", ".ini", ".sh", ".sql", ".csv", ".aidl", ".proto"
        )
    }
}
