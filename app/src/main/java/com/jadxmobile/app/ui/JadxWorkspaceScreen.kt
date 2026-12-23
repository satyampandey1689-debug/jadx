package com.jadxmobile.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jadxmobile.app.R
import com.jadxmobile.app.ui.components.CodeEditorPane
import com.jadxmobile.app.ui.components.EngineSettingsModal
import com.jadxmobile.app.ui.components.OpenProjectsModal
import com.jadxmobile.app.ui.components.PackageTreePane
import com.jadxmobile.app.ui.components.RebuildApkModal
import com.jadxmobile.app.ui.components.SearchModal
import com.jadxmobile.app.ui.i18n.AppStrings
import com.jadxmobile.app.ui.i18n.stringsFor
import com.jadxmobile.app.ui.theme.JadxColors
import kotlinx.coroutines.launch

@Composable
fun JadxWorkspaceScreen(
    viewModel: MainViewModel,
    onPickSystemFile: () -> Unit,
    onExportZip: (String) -> Unit,
    onSaveRebuiltApk: (String) -> Unit,
    onShareOrInstallRebuiltApk: (String) -> Unit,
    onOpenTermux: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(state.language) { stringsFor(state.language) }
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = JadxColors.BgDeep,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            JadxTopBar(
                strings = strings,
                state = state,
                onToggleSidebar = {
                    scope.launch {
                        if (drawerState.isClosed) drawerState.open() else drawerState.close()
                    }
                },
                onToggleLanguage = { viewModel.toggleLanguage() },
                onOpenSettings = { viewModel.openSettingsModal() },
                onOpenSearch = {
                    if (state.activeProject == null) {
                        viewModel.showToast(strings.openProjectFirst)
                    } else {
                        viewModel.openSearchModal()
                    }
                },
                onOpenApkModal = { viewModel.openProjectsModal(OpenModalTab.PROJECTS) }
            )
        },
        bottomBar = {
            DeveloperFooterBar(strings = strings)
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWide = maxWidth >= 840.dp

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    PackageTreePane(
                        strings = strings,
                        project = state.activeProject,
                        collapsePackages = state.collapsePackages,
                        treeCache = state.treeCache,
                        expandedDirs = state.expandedDirs,
                        loadingDirs = state.loadingDirs,
                        activeFilePath = state.activeTabPath,
                        onOpenManifest = {
                            state.activeProject?.manifestPath?.let { viewModel.openFile(it, 1) }
                        },
                        onToggleCollapsePackages = { viewModel.toggleCollapsePackages() },
                        onExportZip = {
                            state.activeProject?.let { onExportZip("${it.id}.zip") }
                        },
                        onOpenRebuild = { viewModel.openRebuildModal() },
                        onToggleDir = { viewModel.toggleDirectory(it) },
                        onOpenFile = { viewModel.openFile(it, 1) },
                        modifier = Modifier.width(300.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(JadxColors.Border)
                    )
                    CodeEditorPane(
                        strings = strings,
                        activeProject = state.activeProject,
                        tabs = state.tabs,
                        activeTab = state.activeTab,
                        isEditing = state.isEditing,
                        editBuffer = state.editBuffer,
                        fontSizeSp = state.fontSizeSp,
                        wrapLines = state.wrapLines,
                        inFileQuery = state.inFileQuery,
                        onActivateTab = { viewModel.activateTab(it) },
                        onCloseTab = { viewModel.closeTab(it) },
                        onInFileQueryChange = { viewModel.updateInFileQuery(it) },
                        onStartEdit = { viewModel.startEditing() },
                        onEditBufferChange = { viewModel.updateEditBuffer(it) },
                        onSaveEdit = { viewModel.saveActiveFile(strings.fileSavedToast) },
                        onCancelEdit = { viewModel.cancelEditing() },
                        onOpenSmali = {
                            viewModel.extractAndOpenSmali(strings.extractingSmali, strings.smaliOpenedToast)
                        },
                        onFontDec = { viewModel.adjustFontSize(-1) },
                        onFontInc = { viewModel.adjustFontSize(1) },
                        onToggleWrap = { viewModel.toggleWrap() },
                        onCopyContent = { viewModel.copyActiveFileContent(strings.copiedToast) },
                        onOpenProjectsModal = { viewModel.openProjectsModal(OpenModalTab.PROJECTS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = true,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = JadxColors.BgPanel,
                            modifier = Modifier.width(300.dp)
                        ) {
                            PackageTreePane(
                                strings = strings,
                                project = state.activeProject,
                                collapsePackages = state.collapsePackages,
                                treeCache = state.treeCache,
                                expandedDirs = state.expandedDirs,
                                loadingDirs = state.loadingDirs,
                                activeFilePath = state.activeTabPath,
                                onOpenManifest = {
                                    state.activeProject?.manifestPath?.let {
                                        viewModel.openFile(it, 1)
                                        scope.launch { drawerState.close() }
                                    }
                                },
                                onToggleCollapsePackages = { viewModel.toggleCollapsePackages() },
                                onExportZip = {
                                    state.activeProject?.let { onExportZip("${it.id}.zip") }
                                },
                                onOpenRebuild = {
                                    scope.launch { drawerState.close() }
                                    viewModel.openRebuildModal()
                                },
                                onToggleDir = { viewModel.toggleDirectory(it) },
                                onOpenFile = { path ->
                                    viewModel.openFile(path, 1)
                                    scope.launch { drawerState.close() }
                                }
                            )
                        }
                    }
                ) {
                    CodeEditorPane(
                        strings = strings,
                        activeProject = state.activeProject,
                        tabs = state.tabs,
                        activeTab = state.activeTab,
                        isEditing = state.isEditing,
                        editBuffer = state.editBuffer,
                        fontSizeSp = state.fontSizeSp,
                        wrapLines = state.wrapLines,
                        inFileQuery = state.inFileQuery,
                        onActivateTab = { viewModel.activateTab(it) },
                        onCloseTab = { viewModel.closeTab(it) },
                        onInFileQueryChange = { viewModel.updateInFileQuery(it) },
                        onStartEdit = { viewModel.startEditing() },
                        onEditBufferChange = { viewModel.updateEditBuffer(it) },
                        onSaveEdit = { viewModel.saveActiveFile(strings.fileSavedToast) },
                        onCancelEdit = { viewModel.cancelEditing() },
                        onOpenSmali = {
                            viewModel.extractAndOpenSmali(strings.extractingSmali, strings.smaliOpenedToast)
                        },
                        onFontDec = { viewModel.adjustFontSize(-1) },
                        onFontInc = { viewModel.adjustFontSize(1) },
                        onToggleWrap = { viewModel.toggleWrap() },
                        onCopyContent = { viewModel.copyActiveFileContent(strings.copiedToast) },
                        onOpenProjectsModal = { viewModel.openProjectsModal(OpenModalTab.PROJECTS) }
                    )
                }
            }
        }
    }

    if (state.showOpenModal) {
        OpenProjectsModal(
            strings = strings,
            state = state,
            onDismiss = { viewModel.closeProjectsModal() },
            onSelectTab = { viewModel.setOpenModalTab(it) },
            onDeobfChange = { viewModel.setDeobf(it) },
            onNoResChange = { viewModel.setNoRes(it) },
            onShowBadCodeChange = { viewModel.setShowBadCode(it) },
            onThreadsChange = { viewModel.setThreads(it) },
            onCancelJob = { viewModel.cancelDecompile() },
            onSelectProject = { viewModel.selectProject(it) },
            onDeleteProject = { viewModel.deleteProject(it) },
            onAppsFilterChange = { viewModel.setAppsFilter(it) },
            onAppsShowSystemChange = { viewModel.setAppsShowSystem(it) },
            onDecompilePath = { path, name -> viewModel.startDecompile(path, name) },
            onPickSystemFile = onPickSystemFile,
            onBrowsePathChange = { viewModel.setBrowsePathInput(it) },
            onBrowseDir = { viewModel.browseDir(it) }
        )
    }

    if (state.showSearchModal) {
        SearchModal(
            strings = strings,
            state = state,
            onDismiss = { viewModel.closeSearchModal() },
            onQueryChange = { viewModel.setSearchQuery(it) },
            onModeChange = { viewModel.setSearchMode(it) },
            onCaseSensitiveChange = { viewModel.setSearchCaseSensitive(it) },
            onRegexChange = { viewModel.setSearchRegex(it) },
            onRunSearch = { viewModel.runSearch() },
            onOpenResult = { path, line ->
                viewModel.closeSearchModal()
                viewModel.openFile(path, line)
            }
        )
    }

    if (state.showRebuildModal) {
        RebuildApkModal(
            strings = strings,
            state = state,
            onDismiss = { viewModel.closeRebuildModal() },
            onStartRebuild = { viewModel.startRebuildApk() },
            onSaveRebuiltApk = {
                state.rebuildJob.outputApkName?.let { onSaveRebuiltApk(it) }
            },
            onShareOrInstallApk = {
                state.rebuildJob.outputApkPath?.let { onShareOrInstallRebuiltApk(it) }
            }
        )
    }

    if (state.showSettingsModal) {
        EngineSettingsModal(
            strings = strings,
            state = state,
            onDismiss = { viewModel.closeSettingsModal() },
            onSelectLanguage = { viewModel.setLanguage(it) },
            onSelectMode = { viewModel.setEngineMode(it) },
            onOpenTermux = onOpenTermux
        )
    }
}

@Composable
private fun JadxTopBar(
    strings: AppStrings,
    state: MainUiState,
    onToggleSidebar: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenApkModal: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(JadxColors.BgPanel)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onToggleSidebar,
                modifier = Modifier.testTag("btn_toggle_tree")
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = strings.menuTreeCd,
                    tint = JadxColors.TextPrimary
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = JadxColors.AccentCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "v${state.jadxVersion}",
                        style = MaterialTheme.typography.labelSmall,
                        color = JadxColors.TextDim
                    )
                }
                Text(
                    text = state.activeProject?.name ?: strings.noProjectSelected,
                    style = MaterialTheme.typography.bodySmall,
                    color = JadxColors.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bilingual EN / हिं pill
            Surface(
                modifier = Modifier
                    .testTag("btn_toggle_language")
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, JadxColors.Border, RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleLanguage),
                color = JadxColors.BgElevated
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.language.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = JadxColors.AccentCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("btn_settings")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = strings.settingsCd,
                    tint = JadxColors.TextPrimary
                )
            }

            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("btn_search_project")
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = strings.searchBtn,
                    tint = JadxColors.TextPrimary
                )
            }

            Surface(
                modifier = Modifier
                    .testTag("btn_open_apk_top")
                    .height(38.dp)
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenApkModal),
                color = JadxColors.AccentCyan
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.openApkBtn,
                        style = MaterialTheme.typography.labelMedium,
                        color = JadxColors.AccentCyanOn,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        HorizontalDivider(color = JadxColors.Border, thickness = 1.dp)
    }
}

@Composable
private fun DeveloperFooterBar(strings: AppStrings) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(JadxColors.BgPanel)
            .navigationBarsPadding()
            .testTag("developer_footer_bar")
    ) {
        HorizontalDivider(color = JadxColors.Border, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_portrait_1798052523877),
                contentDescription = strings.developerCredit,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .border(1.dp, JadxColors.AccentCyan, CircleShape)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.developerCredit,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = JadxColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
