package com.jadxmobile.app.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jadxmobile.app.data.ProjectRepository
import com.jadxmobile.app.engine.DexPatcherEngine
import com.jadxmobile.app.engine.JadxEngine
import com.jadxmobile.app.model.AppLanguage
import com.jadxmobile.app.model.BrowseItem
import com.jadxmobile.app.model.DecompileJobState
import com.jadxmobile.app.model.EngineMode
import com.jadxmobile.app.model.FileContent
import com.jadxmobile.app.model.InstalledAppInfo
import com.jadxmobile.app.model.JobStatus
import com.jadxmobile.app.model.OpenTab
import com.jadxmobile.app.model.ProjectInfo
import com.jadxmobile.app.model.RebuildJobState
import com.jadxmobile.app.model.SearchHit
import com.jadxmobile.app.model.SearchMode
import com.jadxmobile.app.model.TreeNode
import com.jadxmobile.app.service.JadxDecompilerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

enum class OpenModalTab {
    PROJECTS, APPS, PICK_FILE, BROWSE
}

data class MainUiState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val engineMode: EngineMode = EngineMode.STANDALONE,
    val jadxVersion: String = JadxEngine.getVersion(),
    val maxHeapMb: Long = Runtime.getRuntime().maxMemory() / (1024 * 1024),
    val cpuCount: Int = Runtime.getRuntime().availableProcessors(),
    val projects: List<ProjectInfo> = emptyList(),
    val activeProject: ProjectInfo? = null,
    val collapsePackages: Boolean = true,
    val treeCache: Map<String, List<TreeNode>> = emptyMap(),
    val expandedDirs: Set<String> = emptySet(),
    val loadingDirs: Set<String> = emptySet(),
    val tabs: List<OpenTab> = emptyList(),
    val activeTabPath: String? = null,
    val isEditing: Boolean = false,
    val editBuffer: String = "",
    val fontSizeSp: Int = 13,
    val wrapLines: Boolean = false,
    val inFileQuery: String = "",

    // Open/Projects modal
    val showOpenModal: Boolean = false,
    val openModalTab: OpenModalTab = OpenModalTab.PROJECTS,
    val deobf: Boolean = false,
    val noRes: Boolean = false,
    val showBadCode: Boolean = true,
    val threads: Int = 2,
    val decompileJob: DecompileJobState = DecompileJobState(),

    // Installed apps
    val apps: List<InstalledAppInfo> = emptyList(),
    val appsLoading: Boolean = false,
    val appsFilter: String = "",
    val appsShowSystem: Boolean = false,

    // Folder browser
    val browsePath: String = "",
    val browseParent: String? = null,
    val browseItems: List<BrowseItem> = emptyList(),
    val browseError: String? = null,
    val browseLoading: Boolean = false,

    // Global Search modal
    val showSearchModal: Boolean = false,
    val searchQuery: String = "",
    val searchMode: SearchMode = SearchMode.CODE,
    val searchCaseSensitive: Boolean = false,
    val searchRegex: Boolean = false,
    val searchLoading: Boolean = false,
    val searchResults: List<SearchHit> = emptyList(),
    val searchTruncated: Boolean = false,
    val searchError: String? = null,

    // Rebuild APK modal
    val showRebuildModal: Boolean = false,
    val rebuildJob: RebuildJobState = RebuildJobState(),

    // Engine / Language / Diagnostics modal
    val showSettingsModal: Boolean = false,
    val termuxInstalled: Boolean = false,
    val termuxServerAlive: Boolean = false,
    val lastCrashSnippet: String = "",

    val toastMessage: String? = null
) {
    val activeTab: OpenTab?
        get() = tabs.firstOrNull { it.path == activeTabPath }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ProjectRepository(application.applicationContext)
    private val prefs = application.getSharedPreferences("jadx_mobile_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    @Volatile
    private var activeRunHandle: JadxEngine.RunHandle? = null

    init {
        JadxDecompilerService.onCancelRequested = { cancelDecompile() }
        refreshProjects(autoSelectFirst = true)
    }

    private fun loadInitialState(): MainUiState {
        val savedLang = prefs.getString("language", null)
        val lang = when (savedLang) {
            AppLanguage.HINDI.code -> AppLanguage.HINDI
            AppLanguage.ENGLISH.code -> AppLanguage.ENGLISH
            else -> if (Locale.getDefault().language == "hi") AppLanguage.HINDI else AppLanguage.ENGLISH
        }
        val mode = if (prefs.getString("engine_mode", "standalone") == "termux") {
            EngineMode.TERMUX
        } else {
            EngineMode.STANDALONE
        }
        return MainUiState(
            language = lang,
            engineMode = mode,
            browsePath = repo.getDefaultBrowsePath(),
            termuxInstalled = repo.isTermuxInstalled(),
            lastCrashSnippet = repo.readCrashSnippet()
        )
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
        setLanguage(next)
    }

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString("language", lang.code).apply()
        _uiState.update { it.copy(language = lang) }
    }

    fun setEngineMode(mode: EngineMode) {
        prefs.edit().putString("engine_mode", if (mode == EngineMode.TERMUX) "termux" else "standalone").apply()
        _uiState.update { it.copy(engineMode = mode) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun refreshProjects(autoSelectFirst: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val list = repo.listProjects()
            _uiState.update { it.copy(projects = list) }
            if (autoSelectFirst && _uiState.value.activeProject == null && list.isNotEmpty()) {
                selectProject(list.first(), closeModal = false)
            }
        }
    }

    fun selectProject(project: ProjectInfo, closeModal: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            val rootNodes = repo.buildTreeNodes(project.id, "", _uiState.value.collapsePackages)
            _uiState.update {
                it.copy(
                    activeProject = project,
                    tabs = emptyList(),
                    activeTabPath = null,
                    isEditing = false,
                    editBuffer = "",
                    treeCache = mapOf("" to rootNodes),
                    expandedDirs = emptySet(),
                    showOpenModal = if (closeModal) false else it.showOpenModal
                )
            }
            if (!project.manifestPath.isNullOrBlank()) {
                openFile(project.manifestPath, targetLine = 1)
            }
        }
    }

    fun deleteProject(project: ProjectInfo) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteProject(project.id)
            val list = repo.listProjects()
            _uiState.update { state ->
                val cleared = state.activeProject?.id == project.id
                state.copy(
                    projects = list,
                    activeProject = if (cleared) null else state.activeProject,
                    treeCache = if (cleared) emptyMap() else state.treeCache,
                    expandedDirs = if (cleared) emptySet() else state.expandedDirs,
                    tabs = if (cleared) emptyList() else state.tabs,
                    activeTabPath = if (cleared) null else state.activeTabPath,
                    isEditing = if (cleared) false else state.isEditing
                )
            }
        }
    }

    fun toggleCollapsePackages() {
        val next = !_uiState.value.collapsePackages
        val proj = _uiState.value.activeProject
        _uiState.update { it.copy(collapsePackages = next, treeCache = emptyMap(), expandedDirs = emptySet()) }
        if (proj != null) {
            viewModelScope.launch(Dispatchers.IO) {
                val rootNodes = repo.buildTreeNodes(proj.id, "", next)
                _uiState.update { it.copy(treeCache = mapOf("" to rootNodes)) }
            }
        }
    }

    fun toggleDirectory(dirPath: String) {
        val proj = _uiState.value.activeProject ?: return
        val currentlyExpanded = _uiState.value.expandedDirs.contains(dirPath)
        if (currentlyExpanded) {
            _uiState.update { it.copy(expandedDirs = it.expandedDirs - dirPath) }
            return
        }
        _uiState.update { it.copy(expandedDirs = it.expandedDirs + dirPath) }
        if (!_uiState.value.treeCache.containsKey(dirPath)) {
            _uiState.update { it.copy(loadingDirs = it.loadingDirs + dirPath) }
            viewModelScope.launch(Dispatchers.IO) {
                val nodes = runCatching {
                    repo.buildTreeNodes(proj.id, dirPath, _uiState.value.collapsePackages)
                }.getOrDefault(emptyList())
                _uiState.update {
                    it.copy(
                        treeCache = it.treeCache + (dirPath to nodes),
                        loadingDirs = it.loadingDirs - dirPath
                    )
                }
            }
        }
    }

    fun openFile(relPath: String, targetLine: Int = 1) {
        val proj = _uiState.value.activeProject ?: return
        val existing = _uiState.value.tabs.firstOrNull { it.path == relPath }
        if (existing != null) {
            _uiState.update { state ->
                val updatedTabs = state.tabs.map {
                    if (it.path == relPath) it.copy(targetLine = targetLine) else it
                }
                state.copy(
                    tabs = updatedTabs,
                    activeTabPath = relPath,
                    isEditing = false,
                    inFileQuery = ""
                )
            }
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val content = repo.readFileContent(proj.id, relPath)
                val name = when (content) {
                    is FileContent.Text -> content.name
                    is FileContent.Image -> content.name
                    is FileContent.Binary -> content.name
                }
                val newTab = OpenTab(path = relPath, name = name, content = content, targetLine = targetLine)
                _uiState.update { state ->
                    val list = (state.tabs + newTab).takeLast(12)
                    state.copy(
                        tabs = list,
                        activeTabPath = relPath,
                        isEditing = false,
                        inFileQuery = ""
                    )
                }
            } catch (e: Exception) {
                showToast("Error: ${e.message}")
            }
        }
    }

    fun activateTab(relPath: String) {
        _uiState.update {
            it.copy(activeTabPath = relPath, isEditing = false, inFileQuery = "")
        }
    }

    fun closeTab(relPath: String) {
        _uiState.update { state ->
            val idx = state.tabs.indexOfFirst { it.path == relPath }
            if (idx == -1) return@update state
            val updated = state.tabs.toMutableList().apply { removeAt(idx) }
            val nextActive = if (state.activeTabPath == relPath) {
                (updated.getOrNull(idx) ?: updated.getOrNull(idx - 1))?.path
            } else {
                state.activeTabPath
            }
            state.copy(tabs = updated, activeTabPath = nextActive, isEditing = false)
        }
    }

    fun startEditing() {
        val tab = _uiState.value.activeTab ?: return
        val txt = (tab.content as? FileContent.Text)?.content ?: return
        _uiState.update { it.copy(isEditing = true, editBuffer = txt) }
    }

    fun updateEditBuffer(newValue: String) {
        _uiState.update { it.copy(editBuffer = newValue) }
    }

    fun cancelEditing() {
        _uiState.update { it.copy(isEditing = false, editBuffer = "") }
    }

    fun saveActiveFile(savedMessage: String) {
        val proj = _uiState.value.activeProject ?: return
        val tab = _uiState.value.activeTab ?: return
        val textContent = tab.content as? FileContent.Text ?: return
        val newText = _uiState.value.editBuffer

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val updatedMeta = repo.saveFileContent(proj.id, tab.path, newText)
                val updatedContent = textContent.copy(
                    content = newText,
                    sizeBytes = newText.toByteArray(Charsets.UTF_8).size.toLong()
                )
                _uiState.update { state ->
                    val updatedTabs = state.tabs.map {
                        if (it.path == tab.path) it.copy(content = updatedContent) else it
                    }
                    state.copy(
                        activeProject = updatedMeta,
                        tabs = updatedTabs,
                        isEditing = false,
                        editBuffer = "",
                        toastMessage = savedMessage
                    )
                }
            } catch (e: Exception) {
                showToast("Save error: ${e.message}")
            }
        }
    }

    fun extractAndOpenSmali(extractingMsg: String, openedMsg: String) {
        val proj = _uiState.value.activeProject ?: return
        val tab = _uiState.value.activeTab ?: return
        showToast(extractingMsg)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val smaliPath = repo.extractSmaliForJava(proj.id, tab.path)
                // Refresh tree cache so smali/ folder appears
                val rootNodes = repo.buildTreeNodes(proj.id, "", _uiState.value.collapsePackages)
                _uiState.update { it.copy(treeCache = it.treeCache + ("" to rootNodes)) }
                openFile(smaliPath, targetLine = 1)
                showToast(openedMsg)
            } catch (e: Exception) {
                showToast("Smali error: ${e.message}")
            }
        }
    }

    fun adjustFontSize(delta: Int) {
        _uiState.update { it.copy(fontSizeSp = (it.fontSizeSp + delta).coerceIn(9, 22)) }
    }

    fun toggleWrap() {
        _uiState.update { it.copy(wrapLines = !it.wrapLines) }
    }

    fun updateInFileQuery(q: String) {
        _uiState.update { it.copy(inFileQuery = q) }
    }

    fun copyActiveFileContent(copiedMsg: String) {
        val tab = _uiState.value.activeTab ?: return
        val content = if (_uiState.value.isEditing) {
            _uiState.value.editBuffer
        } else {
            (tab.content as? FileContent.Text)?.content ?: return
        }
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(tab.name, content))
        showToast(copiedMsg)
    }

    // Open / Projects Modal
    fun openProjectsModal(tab: OpenModalTab = OpenModalTab.PROJECTS) {
        _uiState.update { it.copy(showOpenModal = true, openModalTab = tab) }
        when (tab) {
            OpenModalTab.PROJECTS -> refreshProjects()
            OpenModalTab.APPS -> loadInstalledApps()
            OpenModalTab.BROWSE -> if (_uiState.value.browseItems.isEmpty()) {
                browseDir(_uiState.value.browsePath)
            }
            OpenModalTab.PICK_FILE -> Unit
        }
    }

    fun closeProjectsModal() {
        _uiState.update { it.copy(showOpenModal = false) }
    }

    fun setOpenModalTab(tab: OpenModalTab) {
        openProjectsModal(tab)
    }

    fun setDeobf(enabled: Boolean) { _uiState.update { it.copy(deobf = enabled) } }
    fun setNoRes(enabled: Boolean) { _uiState.update { it.copy(noRes = enabled) } }
    fun setShowBadCode(enabled: Boolean) { _uiState.update { it.copy(showBadCode = enabled) } }
    fun setThreads(count: Int) { _uiState.update { it.copy(threads = count.coerceIn(1, 6)) } }

    fun loadInstalledApps() {
        _uiState.update { it.copy(appsLoading = true) }
        val includeSys = _uiState.value.appsShowSystem
        viewModelScope.launch(Dispatchers.IO) {
            val list = repo.listInstalledApps(includeSys)
            _uiState.update { it.copy(apps = list, appsLoading = false) }
        }
    }

    fun setAppsFilter(q: String) {
        _uiState.update { it.copy(appsFilter = q) }
    }

    fun setAppsShowSystem(show: Boolean) {
        _uiState.update { it.copy(appsShowSystem = show) }
        loadInstalledApps()
    }

    fun setBrowsePathInput(path: String) {
        _uiState.update { it.copy(browsePath = path) }
    }

    fun browseDir(path: String) {
        _uiState.update { it.copy(browseLoading = true, browseError = null) }
        viewModelScope.launch(Dispatchers.IO) {
            val (resolvedPath, parent, result) = repo.browseDirectory(path)
            result.fold(
                onSuccess = { items ->
                    _uiState.update {
                        it.copy(
                            browsePath = resolvedPath,
                            browseParent = parent,
                            browseItems = items,
                            browseError = null,
                            browseLoading = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            browsePath = resolvedPath,
                            browseParent = parent,
                            browseItems = emptyList(),
                            browseError = err.message,
                            browseLoading = false
                        )
                    }
                }
            )
        }
    }

    fun decompileFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val (file, displayName) = repo.copyUriToUploads(uri)
                startDecompile(file.absolutePath, displayName)
            } catch (e: Exception) {
                showToast("File import error: ${e.message}")
            }
        }
    }

    fun startDecompile(filePath: String, displayName: String) {
        val inputFile = File(filePath)
        if (!inputFile.isFile) {
            showToast("File not found: $filePath")
            return
        }
        val effectiveName = displayName.ifBlank { inputFile.name }
        val projectId = repo.safeSlug(effectiveName)
        val jobId = UUID.randomUUID().toString().replace("-", "").take(12)
        val opts = JadxEngine.Options(
            threads = _uiState.value.threads,
            deobf = _uiState.value.deobf,
            noRes = _uiState.value.noRes,
            showBadCode = _uiState.value.showBadCode
        )

        val handle = JadxEngine.RunHandle()
        activeRunHandle = handle

        _uiState.update {
            it.copy(
                decompileJob = DecompileJobState(
                    id = jobId,
                    projectId = projectId,
                    inputName = effectiveName,
                    status = JobStatus.RUNNING,
                    progress = 5,
                    logs = listOf("Starting JADX for $effectiveName...")
                )
            )
        }

        val appCtx = getApplication<Application>().applicationContext
        JadxDecompilerService.startOrUpdate(appCtx, "JADX Mobile", "Decompiling $effectiveName...")

        viewModelScope.launch(Dispatchers.IO) {
            val outDir = repo.getProjectDir(projectId).apply { mkdirs() }
            handle.setWorkerThread(Thread.currentThread())
            val t0 = System.currentTimeMillis()

            val result = JadxEngine.decompile(
                context = appCtx,
                inputFile = inputFile,
                outDir = outDir,
                options = opts,
                handle = handle,
                callback = object : JadxEngine.Callback {
                    override fun onLog(line: String) {
                        _uiState.update { state ->
                            val nextLogs = (state.decompileJob.logs + line).takeLast(350)
                            state.copy(decompileJob = state.decompileJob.copy(logs = nextLogs))
                        }
                    }

                    override fun onProgress(percent: Int) {
                        _uiState.update { state ->
                            state.copy(decompileJob = state.decompileJob.copy(progress = percent))
                        }
                    }
                }
            )

            val elapsed = Math.round((System.currentTimeMillis() - t0) / 10.0) / 100.0
            JadxDecompilerService.stop(appCtx)
            activeRunHandle = null

            if (result.cancelled || handle.isCancelled()) {
                outDir.deleteRecursively()
                _uiState.update {
                    it.copy(
                        decompileJob = it.decompileJob.copy(
                            status = JobStatus.CANCELLED,
                            elapsedSec = elapsed
                        )
                    )
                }
                return@launch
            }

            val stats = repo.computeDirStats(outDir)
            val totalOut = stats.sourceFiles + stats.resourceFiles
            if (result.success || totalOut > 0) {
                val meta = ProjectInfo(
                    id = projectId,
                    name = effectiveName,
                    sourcePath = inputFile.absolutePath,
                    createdAt = System.currentTimeMillis() / 1000L,
                    elapsedSec = elapsed,
                    errorsCount = result.errorsCount,
                    warnsCount = result.warnsCount,
                    sourceFiles = stats.sourceFiles,
                    resourceFiles = stats.resourceFiles,
                    sizeBytes = stats.sizeBytes,
                    manifestPath = stats.manifestPath,
                    modifiedFiles = emptyList()
                )
                repo.writeProjectMeta(outDir, meta)
                val updatedList = repo.listProjects()
                _uiState.update {
                    it.copy(
                        projects = updatedList,
                        decompileJob = it.decompileJob.copy(
                            status = JobStatus.DONE,
                            progress = 100,
                            elapsedSec = elapsed,
                            project = meta
                        )
                    )
                }
                selectProject(meta, closeModal = true)
            } else {
                outDir.deleteRecursively()
                _uiState.update {
                    it.copy(
                        decompileJob = it.decompileJob.copy(
                            status = JobStatus.ERROR,
                            elapsedSec = elapsed,
                            error = result.errorMessage ?: "Decompilation produced no output files"
                        )
                    )
                }
            }
        }
    }

    fun cancelDecompile() {
        activeRunHandle?.cancel()
    }

    // Search Modal
    fun openSearchModal() {
        if (_uiState.value.activeProject == null) return
        _uiState.update { it.copy(showSearchModal = true) }
    }

    fun closeSearchModal() {
        _uiState.update { it.copy(showSearchModal = false) }
    }

    fun setSearchQuery(q: String) { _uiState.update { it.copy(searchQuery = q) } }
    fun setSearchMode(m: SearchMode) { _uiState.update { it.copy(searchMode = m) } }
    fun setSearchCaseSensitive(v: Boolean) { _uiState.update { it.copy(searchCaseSensitive = v) } }
    fun setSearchRegex(v: Boolean) { _uiState.update { it.copy(searchRegex = v) } }

    fun runSearch() {
        val proj = _uiState.value.activeProject ?: return
        val q = _uiState.value.searchQuery.trim()
        if (q.isEmpty()) return

        _uiState.update { it.copy(searchLoading = true, searchError = null) }
        val mode = _uiState.value.searchMode
        val rx = _uiState.value.searchRegex
        val cs = _uiState.value.searchCaseSensitive

        viewModelScope.launch(Dispatchers.IO) {
            val bundle = repo.searchProject(proj.id, q, mode, rx, cs)
            _uiState.update {
                it.copy(
                    searchLoading = false,
                    searchResults = bundle.results,
                    searchTruncated = bundle.truncated,
                    searchError = bundle.error
                )
            }
        }
    }

    // Rebuild Modal
    fun openRebuildModal() {
        if (_uiState.value.activeProject == null) return
        _uiState.update { it.copy(showRebuildModal = true) }
    }

    fun closeRebuildModal() {
        _uiState.update { it.copy(showRebuildModal = false) }
    }

    fun startRebuildApk() {
        val proj = _uiState.value.activeProject ?: return
        val origApk = File(proj.sourcePath)
        if (!origApk.isFile) {
            _uiState.update {
                it.copy(
                    rebuildJob = RebuildJobState(
                        status = JobStatus.ERROR,
                        error = "Original APK not found: ${proj.sourcePath}",
                        logs = listOf("ERROR: Original APK not found at ${proj.sourcePath}")
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                rebuildJob = RebuildJobState(
                    status = JobStatus.RUNNING,
                    progress = 6,
                    logs = listOf("Starting APK rebuild...")
                )
            )
        }

        val appCtx = getApplication<Application>().applicationContext
        val projectDir = repo.getProjectDir(proj.id)
        val outName = "${proj.id}_rebuilt.apk"
        val outApk = File(File(projectDir, "rebuilt"), outName)

        viewModelScope.launch(Dispatchers.IO) {
            val t0 = System.currentTimeMillis()
            try {
                DexPatcherEngine.rebuildAndSignApk(
                    context = appCtx,
                    origApk = origApk,
                    projectDir = projectDir,
                    modifiedFiles = proj.modifiedFiles,
                    outputSignedApk = outApk
                ) { msg, pct ->
                    _uiState.update { state ->
                        val nextLogs = (state.rebuildJob.logs + msg).takeLast(300)
                        state.copy(
                            rebuildJob = state.rebuildJob.copy(
                                logs = nextLogs,
                                progress = pct ?: state.rebuildJob.progress
                            )
                        )
                    }
                }
                val elapsed = Math.round((System.currentTimeMillis() - t0) / 10.0) / 100.0
                _uiState.update {
                    it.copy(
                        rebuildJob = it.rebuildJob.copy(
                            status = JobStatus.DONE,
                            progress = 100,
                            elapsedSec = elapsed,
                            outputApkPath = outApk.absolutePath,
                            outputApkName = outName
                        )
                    )
                }
            } catch (t: Throwable) {
                val elapsed = Math.round((System.currentTimeMillis() - t0) / 10.0) / 100.0
                val err = "${t.javaClass.simpleName}: ${t.message ?: "Rebuild failed"}"
                _uiState.update {
                    it.copy(
                        rebuildJob = it.rebuildJob.copy(
                            status = JobStatus.ERROR,
                            elapsedSec = elapsed,
                            error = err,
                            logs = it.rebuildJob.logs + "ERROR: $err"
                        )
                    )
                }
            }
        }
    }

    fun exportProjectZipToUri(destUri: Uri, doneMsg: String) {
        val proj = _uiState.value.activeProject ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                    repo.exportProjectToOutputStream(proj.id, out)
                }
                showToast(doneMsg)
            } catch (e: Exception) {
                showToast("ZIP export error: ${e.message}")
            }
        }
    }

    fun saveRebuiltApkToUri(destUri: Uri, doneMsg: String) {
        val path = _uiState.value.rebuildJob.outputApkPath ?: return
        val src = File(path)
        if (!src.isFile) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repo.copyFileToUri(src, destUri)
                showToast(doneMsg)
            } catch (e: Exception) {
                showToast("Save APK error: ${e.message}")
            }
        }
    }

    // Settings / Engine Modal
    fun openSettingsModal() {
        _uiState.update {
            it.copy(
                showSettingsModal = true,
                termuxInstalled = repo.isTermuxInstalled(),
                lastCrashSnippet = repo.readCrashSnippet()
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val alive = repo.probeTermuxServer()
            _uiState.update { it.copy(termuxServerAlive = alive) }
        }
    }

    fun closeSettingsModal() {
        _uiState.update { it.copy(showSettingsModal = false) }
    }
}
