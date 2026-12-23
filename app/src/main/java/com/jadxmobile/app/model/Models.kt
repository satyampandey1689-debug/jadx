package com.jadxmobile.app.model

enum class AppLanguage(val code: String, val shortLabel: String, val displayName: String) {
    ENGLISH("en", "EN", "English"),
    HINDI("hi", "हिं", "हिन्दी")
}

enum class EngineMode {
    STANDALONE,
    TERMUX
}

data class ProjectInfo(
    val id: String,
    val name: String,
    val sourcePath: String = "",
    val createdAt: Long = 0L,
    val elapsedSec: Double = 0.0,
    val errorsCount: Int = 0,
    val warnsCount: Int = 0,
    val sourceFiles: Int = 0,
    val resourceFiles: Int = 0,
    val sizeBytes: Long = 0L,
    val manifestPath: String? = null,
    val modifiedFiles: List<String> = emptyList()
)

data class TreeNode(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L,
    val extension: String = ""
)

sealed interface FileContent {
    data class Text(
        val path: String,
        val name: String,
        val extension: String,
        val sizeBytes: Long,
        val truncated: Boolean,
        val content: String
    ) : FileContent

    data class Image(
        val path: String,
        val name: String,
        val sizeBytes: Long,
        val absolutePath: String
    ) : FileContent

    data class Binary(
        val path: String,
        val name: String,
        val sizeBytes: Long,
        val absolutePath: String
    ) : FileContent
}

data class OpenTab(
    val path: String,
    val name: String,
    val content: FileContent,
    val targetLine: Int = 1
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val apkPath: String,
    val sizeBytes: Long,
    val isSystem: Boolean
)

data class BrowseItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L,
    val modifiedEpochSec: Long = 0L
)

enum class SearchMode {
    CODE,
    CLASS,
    RESOURCES,
    ALL
}

data class SearchHit(
    val path: String,
    val name: String,
    val line: Int,
    val snippet: String
)

enum class JobStatus {
    IDLE,
    QUEUED,
    RUNNING,
    DONE,
    ERROR,
    CANCELLED
}

data class DecompileJobState(
    val id: String = "",
    val projectId: String = "",
    val inputName: String = "",
    val status: JobStatus = JobStatus.IDLE,
    val progress: Int = 0,
    val elapsedSec: Double = 0.0,
    val logs: List<String> = emptyList(),
    val error: String? = null,
    val project: ProjectInfo? = null
)

data class RebuildJobState(
    val status: JobStatus = JobStatus.IDLE,
    val progress: Int = 0,
    val elapsedSec: Double = 0.0,
    val logs: List<String> = emptyList(),
    val error: String? = null,
    val outputApkPath: String? = null,
    val outputApkName: String? = null
)

data class SearchResultBundle(
    val results: List<SearchHit> = emptyList(),
    val truncated: Boolean = false,
    val error: String? = null
)
