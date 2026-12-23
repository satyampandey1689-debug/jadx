package com.jadxmobile.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jadxmobile.app.model.DecompileJobState
import com.jadxmobile.app.model.JobStatus
import com.jadxmobile.app.model.ProjectInfo
import com.jadxmobile.app.ui.MainUiState
import com.jadxmobile.app.ui.OpenModalTab
import com.jadxmobile.app.ui.i18n.AppStrings
import com.jadxmobile.app.ui.theme.JadxColors
import com.jadxmobile.app.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpenProjectsModal(
    strings: AppStrings,
    state: MainUiState,
    onDismiss: () -> Unit,
    onSelectTab: (OpenModalTab) -> Unit,
    onDeobfChange: (Boolean) -> Unit,
    onNoResChange: (Boolean) -> Unit,
    onShowBadCodeChange: (Boolean) -> Unit,
    onThreadsChange: (Int) -> Unit,
    onCancelJob: () -> Unit,
    onSelectProject: (ProjectInfo) -> Unit,
    onDeleteProject: (ProjectInfo) -> Unit,
    onAppsFilterChange: (String) -> Unit,
    onAppsShowSystemChange: (Boolean) -> Unit,
    onDecompilePath: (String, String) -> Unit,
    onPickSystemFile: () -> Unit,
    onBrowsePathChange: (String) -> Unit,
    onBrowseDir: (String) -> Unit
) {
    var optionsExpanded by remember { mutableStateOf(false) }
    var projectToDelete by remember { mutableStateOf<ProjectInfo?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(14.dp),
            color = JadxColors.BgPanel,
            border = androidx.compose.foundation.BorderStroke(1.dp, JadxColors.Border)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.openProjectsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = JadxColors.TextPrimary
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("btn_close_open_modal")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.closeBtn,
                            tint = JadxColors.TextDim
                        )
                    }
                }
                HorizontalDivider(color = JadxColors.Border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Segmented Tabs
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ModalTabChip(
                            label = strings.tabProjects,
                            selected = state.openModalTab == OpenModalTab.PROJECTS,
                            testTag = "tab_projects",
                            onClick = { onSelectTab(OpenModalTab.PROJECTS) }
                        )
                        ModalTabChip(
                            label = strings.tabApps,
                            selected = state.openModalTab == OpenModalTab.APPS,
                            testTag = "tab_apps",
                            onClick = { onSelectTab(OpenModalTab.APPS) }
                        )
                        ModalTabChip(
                            label = strings.tabPickFile,
                            selected = state.openModalTab == OpenModalTab.PICK_FILE,
                            testTag = "tab_pick_file",
                            onClick = { onSelectTab(OpenModalTab.PICK_FILE) }
                        )
                        ModalTabChip(
                            label = strings.tabBrowse,
                            selected = state.openModalTab == OpenModalTab.BROWSE,
                            testTag = "tab_browse",
                            onClick = { onSelectTab(OpenModalTab.BROWSE) }
                        )
                    }

                    // Collapsible JADX Options
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(JadxColors.BgDeep)
                            .border(1.dp, JadxColors.Border, RoundedCornerShape(8.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { optionsExpanded = !optionsExpanded }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.decompileOptionsTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = JadxColors.AccentCyan
                            )
                            Icon(
                                imageVector = if (optionsExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                contentDescription = null,
                                tint = JadxColors.AccentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        AnimatedVisibility(visible = optionsExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 12.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    OptionCheck(strings.optDeobf, state.deobf, onDeobfChange)
                                    OptionCheck(strings.optNoRes, state.noRes, onNoResChange)
                                    OptionCheck(strings.optShowBadCode, state.showBadCode, onShowBadCodeChange)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(start = 6.dp)
                                ) {
                                    Text(
                                        text = "${strings.optThreads}:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JadxColors.TextDim
                                    )
                                    listOf(1, 2, 4, 6).forEach { count ->
                                        val selected = state.threads == count
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .border(
                                                    1.dp,
                                                    if (selected) JadxColors.AccentCyan else JadxColors.Border,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .clickable { onThreadsChange(count) },
                                            color = if (selected) JadxColors.AccentBg else JadxColors.BgElevated
                                        ) {
                                            Text(
                                                text = count.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) JadxColors.AccentCyan else JadxColors.TextPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Job Progress Box
                    if (state.decompileJob.status != JobStatus.IDLE) {
                        DecompileJobCard(
                            strings = strings,
                            job = state.decompileJob,
                            onCancel = onCancelJob
                        )
                    }

                    // Active Tab Body
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        when (state.openModalTab) {
                            OpenModalTab.PROJECTS -> ProjectsTabPane(
                                strings = strings,
                                projects = state.projects,
                                onSelect = onSelectProject,
                                onRequestDelete = { projectToDelete = it }
                            )

                            OpenModalTab.APPS -> AppsTabPane(
                                strings = strings,
                                state = state,
                                onFilterChange = onAppsFilterChange,
                                onShowSystemChange = onAppsShowSystemChange,
                                onDecompileApp = { app ->
                                    onDecompilePath(app.apkPath, "${app.label}.apk")
                                }
                            )

                            OpenModalTab.PICK_FILE -> PickFileTabPane(
                                strings = strings,
                                onPickSystemFile = onPickSystemFile
                            )

                            OpenModalTab.BROWSE -> BrowseTabPane(
                                strings = strings,
                                state = state,
                                onPathChange = onBrowsePathChange,
                                onBrowseDir = onBrowseDir,
                                onDecompileFile = { item ->
                                    onDecompilePath(item.path, item.name)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (projectToDelete != null) {
        val target = projectToDelete!!
        AlertDialog(
            onDismissRequest = { projectToDelete = null },
            containerColor = JadxColors.BgPanel,
            title = { Text(strings.confirmDeleteTitle, color = JadxColors.TextPrimary) },
            text = {
                Text(
                    "${strings.confirmDeleteMsg}\n${target.name}",
                    color = JadxColors.TextDim
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProject(target)
                    projectToDelete = null
                }) {
                    Text(strings.deleteBtn, color = JadxColors.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { projectToDelete = null }) {
                    Text(strings.cancelBtn, color = JadxColors.TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun DecompileJobCard(
    strings: AppStrings,
    job: DecompileJobState,
    onCancel: () -> Unit
) {
    val title = when (job.status) {
        JobStatus.DONE -> "${strings.decompileDoneMsg} (${job.elapsedSec}s): ${job.inputName}"
        JobStatus.ERROR -> "${strings.decompileErrorMsg}: ${job.error.orEmpty()}"
        JobStatus.CANCELLED -> strings.decompileCancelledMsg
        else -> "${strings.decompilingTitle} ${job.inputName} (${job.progress}%)"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(JadxColors.BgDeep)
            .border(1.dp, JadxColors.Border, RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (job.status == JobStatus.ERROR) JadxColors.Red else JadxColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (job.status == JobStatus.RUNNING || job.status == JobStatus.QUEUED) {
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onCancel,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JadxColors.Red),
                    border = androidx.compose.foundation.BorderStroke(1.dp, JadxColors.Red.copy(alpha = 0.5f))
                ) {
                    Text(strings.cancelBtn)
                }
            }
        }
        LinearProgressIndicator(
            progress = { (job.progress.coerceIn(0, 100)) / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (job.status == JobStatus.ERROR) JadxColors.Red else JadxColors.AccentCyan,
            trackColor = JadxColors.BgElevated
        )
        val logScroll = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp, max = 140.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(JadxColors.BgEditor)
                .verticalScroll(logScroll)
                .padding(8.dp)
        ) {
            Text(
                text = job.logs.joinToString("\n"),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = JadxColors.TextPrimary
            )
        }
    }
}

@Composable
private fun ProjectsTabPane(
    strings: AppStrings,
    projects: List<ProjectInfo>,
    onSelect: (ProjectInfo) -> Unit,
    onRequestDelete: (ProjectInfo) -> Unit
) {
    if (projects.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)) {
            Text(
                text = strings.noProjectsYet,
                style = MaterialTheme.typography.bodyMedium,
                color = JadxColors.TextDim
            )
        }
        return
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(projects, key = { it.id }) { proj ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .border(1.dp, JadxColors.Border, RoundedCornerShape(9.dp))
                    .clickable { onSelect(proj) },
                color = JadxColors.BgElevated
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Inventory2,
                        contentDescription = null,
                        tint = JadxColors.AccentCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = proj.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = JadxColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${strings.codeStatsLabel}: ${proj.sourceFiles} · ${strings.resStatsLabel}: ${proj.resourceFiles} · ${formatSize(proj.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = JadxColors.TextDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onRequestDelete(proj) }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = strings.deleteBtn,
                            tint = JadxColors.Red
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppsTabPane(
    strings: AppStrings,
    state: MainUiState,
    onFilterChange: (String) -> Unit,
    onShowSystemChange: (Boolean) -> Unit,
    onDecompileApp: (com.jadxmobile.app.model.InstalledAppInfo) -> Unit
) {
    val filtered = remember(state.apps, state.appsFilter) {
        val q = state.appsFilter.trim().lowercase()
        if (q.isEmpty()) state.apps
        else state.apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.appsFilter,
                onValueChange = onFilterChange,
                placeholder = { Text(strings.searchAppsHint, fontSize = 12.sp) },
                singleLine = true,
                colors = jadxFieldColors(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("apps_filter_input")
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(48.dp)
                    .clickable { onShowSystemChange(!state.appsShowSystem) }
            ) {
                Checkbox(
                    checked = state.appsShowSystem,
                    onCheckedChange = onShowSystemChange,
                    colors = CheckboxDefaults.colors(checkedColor = JadxColors.AccentCyan)
                )
                Text(
                    text = strings.showSystemApps,
                    style = MaterialTheme.typography.bodySmall,
                    color = JadxColors.TextPrimary
                )
            }
        }

        if (state.appsLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = JadxColors.AccentCyan)
            }
        } else if (filtered.isEmpty()) {
            Text(
                text = strings.noAppsFound,
                style = MaterialTheme.typography.bodySmall,
                color = JadxColors.TextDim
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered.take(150), key = { it.packageName }) { app ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .border(1.dp, JadxColors.Border, RoundedCornerShape(9.dp)),
                        color = JadxColors.BgElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Android,
                                contentDescription = null,
                                tint = JadxColors.Green,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = JadxColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${app.packageName} · ${formatSize(app.sizeBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JadxColors.TextDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onDecompileApp(app) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = JadxColors.AccentCyan,
                                    contentColor = JadxColors.AccentCyanOn
                                ),
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(strings.decompileBtn, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickFileTabPane(
    strings: AppStrings,
    onPickSystemFile: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = strings.pickFileDesc,
            style = MaterialTheme.typography.bodyMedium,
            color = JadxColors.TextDim
        )
        Button(
            onClick = onPickSystemFile,
            colors = ButtonDefaults.buttonColors(
                containerColor = JadxColors.AccentCyan,
                contentColor = JadxColors.AccentCyanOn
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("btn_system_file_picker")
        ) {
            Icon(imageVector = Icons.Filled.FolderOpen, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.chooseFileBtn, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrowseTabPane(
    strings: AppStrings,
    state: MainUiState,
    onPathChange: (String) -> Unit,
    onBrowseDir: (String) -> Unit,
    onDecompileFile: (com.jadxmobile.app.model.BrowseItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModalTabChip("Download", false, "chip_dl") { onBrowseDir("/sdcard/Download") }
            ModalTabChip("/sdcard", false, "chip_sd") { onBrowseDir("/sdcard") }
            if (state.browseParent != null) {
                ModalTabChip(strings.browseUpBtn, false, "chip_up", Icons.Filled.ArrowUpward) {
                    onBrowseDir(state.browseParent)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = state.browsePath,
                onValueChange = onPathChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = JadxColors.TextPrimary
                ),
                colors = jadxFieldColors(),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onBrowseDir(state.browsePath) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = JadxColors.BgElevated,
                    contentColor = JadxColors.TextPrimary
                )
            ) {
                Text(strings.browseGoBtn)
            }
        }

        if (state.browseLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = JadxColors.AccentCyan)
            }
        } else if (state.browseError != null) {
            Text(state.browseError, color = JadxColors.Red, style = MaterialTheme.typography.bodySmall)
        } else if (state.browseItems.isEmpty()) {
            Text(strings.browseEmptyMsg, color = JadxColors.TextDim, style = MaterialTheme.typography.bodySmall)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(state.browseItems, key = { it.path }) { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, JadxColors.Border, RoundedCornerShape(8.dp))
                            .clickable {
                                if (item.isDirectory) onBrowseDir(item.path)
                                else onDecompileFile(item)
                            },
                        color = JadxColors.BgElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (item.isDirectory) Icons.Filled.Folder else Icons.Filled.Inventory2,
                                contentDescription = null,
                                tint = if (item.isDirectory) JadxColors.Yellow else JadxColors.AccentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JadxColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!item.isDirectory) {
                                    Text(
                                        text = formatSize(item.sizeBytes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JadxColors.TextDim
                                    )
                                }
                            }
                            if (!item.isDirectory) {
                                Button(
                                    onClick = { onDecompileFile(item) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = JadxColors.AccentCyan,
                                        contentColor = JadxColors.AccentCyanOn
                                    )
                                ) {
                                    Text(strings.decompileBtn, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModalTabChip(
    label: String,
    selected: Boolean,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .testTag(testTag)
            .height(36.dp)
            .clip(RoundedCornerShape(7.dp))
            .border(
                1.dp,
                if (selected) JadxColors.AccentCyan else JadxColors.Border,
                RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onClick),
        color = if (selected) JadxColors.AccentBg else JadxColors.BgElevated,
        shape = RoundedCornerShape(7.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) JadxColors.AccentCyan else JadxColors.TextPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) JadxColors.AccentCyan else JadxColors.TextPrimary
            )
        }
    }
}

@Composable
private fun OptionCheck(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { onCheckedChange(!checked) }
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = JadxColors.AccentCyan)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = JadxColors.TextPrimary
        )
    }
}

@Composable
fun jadxFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = JadxColors.TextPrimary,
    unfocusedTextColor = JadxColors.TextPrimary,
    focusedContainerColor = JadxColors.BgDeep,
    unfocusedContainerColor = JadxColors.BgDeep,
    focusedBorderColor = JadxColors.AccentCyan,
    unfocusedBorderColor = JadxColors.Border,
    cursorColor = JadxColors.AccentCyan
)
