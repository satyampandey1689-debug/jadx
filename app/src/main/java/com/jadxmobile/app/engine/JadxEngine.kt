package com.jadxmobile.app.engine

import android.content.Context
import jadx.api.JadxArgs
import jadx.api.JadxDecompiler
import jadx.api.args.GeneratedRenamesMappingFileMode
import jadx.api.impl.NoOpCodeCache
import jadx.api.plugins.JadxPlugin
import jadx.api.plugins.loader.JadxPluginLoader
import jadx.api.utils.tasks.ITaskExecutor
import jadx.core.plugins.files.IJadxFilesGetter
import jadx.plugins.input.aab.AabInputPlugin
import jadx.plugins.input.apkm.ApkmInputPlugin
import jadx.plugins.input.dex.DexInputPlugin
import jadx.plugins.input.java.JavaInputPlugin
import jadx.plugins.input.smali.SmaliInputPlugin
import jadx.plugins.input.xapk.XApkInputPlugin
import jadx.plugins.mappings.RenameMappingsPlugin
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.nio.charset.StandardCharsets
import java.nio.file.Path
import java.util.Date
import java.util.concurrent.atomic.AtomicBoolean

object JadxEngine {

    data class Options(
        val threads: Int = 2,
        val deobf: Boolean = false,
        val noRes: Boolean = false,
        val showBadCode: Boolean = true
    )

    data class Result(
        val success: Boolean = false,
        val cancelled: Boolean = false,
        val errorsCount: Int = 0,
        val warnsCount: Int = 0,
        val classesCount: Int = 0,
        val resourcesCount: Int = 0,
        val errorMessage: String? = null
    )

    interface Callback {
        fun onLog(line: String)
        fun onProgress(percent: Int)
    }

    class RunHandle {
        private val cancelled = AtomicBoolean(false)

        @Volatile
        private var executor: ITaskExecutor? = null

        @Volatile
        private var workerThread: Thread? = null

        fun setWorkerThread(thread: Thread?) {
            workerThread = thread
        }

        fun setExecutor(exec: ITaskExecutor?) {
            executor = exec
            if (cancelled.get() && exec != null) {
                runCatching { exec.terminate() }
            }
        }

        fun isCancelled(): Boolean = cancelled.get()

        fun cancel() {
            cancelled.set(true)
            executor?.let { runCatching { it.terminate() } }
            workerThread?.interrupt()
        }
    }

    fun getVersion(): String {
        return runCatching {
            val v = JadxDecompiler.getVersion()?.trim().orEmpty()
            if (v.isNotEmpty() && !v.equals("dev", ignoreCase = true)) v else "1.5.6"
        }.getOrDefault("1.5.6")
    }

    fun configureSystemProperties(context: Context) {
        val filesDir = context.filesDir
        val tmpDir = File(context.cacheDir, "jadx-tmp").apply { mkdirs() }
        System.setProperty("user.home", filesDir.absolutePath)
        System.setProperty("java.io.tmpdir", tmpDir.absolutePath)
        System.setProperty("org.slf4j.simpleLogger.defaultLogLevel", "warn")
    }

    fun saveCrashLog(context: Context, tag: String, throwable: Throwable) {
        runCatching {
            val sw = StringWriter()
            val pw = PrintWriter(sw)
            pw.println("=== $tag (${Date()}) ===")
            throwable.printStackTrace(pw)
            pw.flush()
            File(context.filesDir, "last_crash.txt").writeText(sw.toString(), StandardCharsets.UTF_8)
        }
    }

    fun readLastCrashSnippet(context: Context, maxChars: Int = 500): String {
        val file = File(context.filesDir, "last_crash.txt")
        if (!file.isFile || file.length() == 0L) return ""
        return runCatching {
            val txt = file.readText(StandardCharsets.UTF_8)
            if (txt.length > maxChars) txt.takeLast(maxChars) else txt
        }.getOrDefault("")
    }

    fun createBundledPlugins(): List<JadxPlugin> = listOf(
        DexInputPlugin(),
        SmaliInputPlugin(),
        JavaInputPlugin(),
        XApkInputPlugin(),
        ApkmInputPlugin(),
        AabInputPlugin(),
        RenameMappingsPlugin()
    )

    fun decompile(
        context: Context,
        inputFile: File,
        outDir: File,
        options: Options,
        handle: RunHandle,
        callback: Callback
    ): Result {
        try {
            configureSystemProperties(context)
            System.gc()

            val cfgDir = File(context.filesDir, "jadx-config").apply { mkdirs() }
            val cacheDir = File(context.cacheDir, "jadx-cache").apply { mkdirs() }
            val tmpDir = File(context.cacheDir, "jadx-tmp").apply { mkdirs() }
            outDir.mkdirs()

            val threads = options.threads.coerceIn(1, 6)
            val args = JadxArgs().apply {
                setInputFile(inputFile)
                setOutDir(outDir)
                threadsCount = threads
                isShowInconsistentCode = options.showBadCode
                isDeobfuscationOn = options.deobf
                generatedRenamesMappingFile = File(outDir, "deobf.jobf")
                generatedRenamesMappingFileMode = if (options.deobf) {
                    GeneratedRenamesMappingFileMode.OVERWRITE
                } else {
                    GeneratedRenamesMappingFileMode.IGNORE
                }
                isSkipResources = options.noRes
                isUseImports = true
                isUseHeadersForDetectResourceExtensions = false
                codeCache = NoOpCodeCache.INSTANCE
                filesGetter = object : IJadxFilesGetter {
                    override fun getConfigDir(): Path = cfgDir.toPath()
                    override fun getCacheDir(): Path = cacheDir.toPath()
                    override fun getTempDir(): Path = tmpDir.toPath()
                }
                pluginLoader = object : JadxPluginLoader {
                    override fun load(): List<JadxPlugin> = createBundledPlugins()
                    override fun close() = Unit
                }
            }

            val maxHeapMb = Runtime.getRuntime().maxMemory() / (1024 * 1024)
            callback.onLog(
                "JADX ${getVersion()} · Threads: $threads · Heap: ${maxHeapMb}MB" +
                    if (options.deobf) " · Deobf" else ""
            )
            callback.onLog("Input: ${inputFile.name} (${inputFile.length() / 1024} KB)")
            callback.onProgress(5)

            JadxDecompiler(args).use { jadx ->
                if (handle.isCancelled()) return Result(cancelled = true)

                callback.onLog(
                    if (options.deobf) "Loading DEX, resources & running deobfuscation..."
                    else "Loading DEX/classes & resources..."
                )
                jadx.load()
                if (handle.isCancelled()) return Result(cancelled = true)

                val classesCount = jadx.classes.size
                val resourcesCount = jadx.resources.size
                callback.onLog("Loaded classes: $classesCount, resources: $resourcesCount")
                callback.onProgress(15)

                val executor = jadx.saveTaskExecutor
                handle.setExecutor(executor)
                val totalTasks = executor.tasksCount.coerceAtLeast(1)
                callback.onLog("Decompiling ($totalTasks tasks)...")
                executor.execute()

                var lastLoggedPct = -1
                while (executor.isRunning) {
                    if (handle.isCancelled()) {
                        executor.terminate()
                        break
                    }
                    val done = executor.progress
                    val pct = 15 + ((done * 84L) / totalTasks).coerceAtMost(84L).toInt()
                    callback.onProgress(pct)
                    if (pct - lastLoggedPct >= 10) {
                        lastLoggedPct = pct
                        callback.onLog("Progress: $pct% ($done/$totalTasks)")
                    }
                    try {
                        Thread.sleep(250)
                    } catch (_: InterruptedException) {
                        if (handle.isCancelled()) {
                            executor.terminate()
                            break
                        }
                    }
                }
                executor.awaitTermination()

                if (handle.isCancelled()) {
                    callback.onLog("Decompilation cancelled by user.")
                    return Result(cancelled = true)
                }

                val errorsCount = jadx.errorsCount
                val warnsCount = jadx.warnsCount
                callback.onProgress(100)
                callback.onLog("Completed! Errors: $errorsCount, Warnings: $warnsCount")
                return Result(
                    success = true,
                    errorsCount = errorsCount,
                    warnsCount = warnsCount,
                    classesCount = classesCount,
                    resourcesCount = resourcesCount
                )
            }
        } catch (oom: OutOfMemoryError) {
            System.gc()
            saveCrashLog(context, "JadxEngine OOM", oom)
            val msg = "Out of memory (OOM). Try 1 thread and/or 'Code only (No resources)'."
            callback.onLog("ERROR: $msg")
            return Result(errorMessage = msg)
        } catch (soe: StackOverflowError) {
            saveCrashLog(context, "JadxEngine StackOverflow", soe)
            val msg = "StackOverflowError on complex obfuscated class."
            callback.onLog("ERROR: $msg")
            return Result(errorMessage = msg)
        } catch (t: Throwable) {
            if (handle.isCancelled()) {
                callback.onLog("Decompilation cancelled.")
                return Result(cancelled = true)
            }
            saveCrashLog(context, "JadxEngine Error", t)
            val msg = "${t.javaClass.simpleName}: ${t.message ?: "Unknown error"}"
            callback.onLog("ERROR: $msg")
            return Result(errorMessage = msg)
        } finally {
            handle.setExecutor(null)
            System.gc()
        }
    }
}
