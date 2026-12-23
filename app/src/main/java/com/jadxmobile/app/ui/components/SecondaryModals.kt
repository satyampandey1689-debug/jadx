package com.jadxmobile.app.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jadxmobile.app.R
import com.jadxmobile.app.model.AppLanguage
import com.jadxmobile.app.model.EngineMode
import com.jadxmobile.app.model.JobStatus
import com.jadxmobile.app.model.SearchMode
import com.jadxmobile.app.ui.MainUiState
import com.jadxmobile.app.ui.i18n.AppStrings
import com.jadxmobile.app.ui.theme.JadxColors
import com.jadxmobile.app.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchModal(
    strings: AppStrings,
    state: MainUiState,
    onDismiss: () -> Unit,
    onQueryChange: (String) -> Unit,
    onModeChange: (SearchMode) -> Unit,
    onCaseSensitiveChange: (Boolean) -> Unit,
    onRegexChange: (Boolean) -> Unit,
    onRunSearch: () -> Unit,
    onOpenResult: (String, Int) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 720.dp)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(14.dp),
            color = JadxColors.BgPanel,
            border = androidx.compose.foundation.BorderStroke(1.dp, JadxColors.Border)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.searchModalTitle, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = strings.closeBtn, tint = JadxColors.TextDim)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onQueryChange,
                            placeholder = { Text(strings.searchQueryHint, fontSize = 13.sp) },
                            singleLine = true,
                            colors = jadxFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("search_query_input")
                        )
                        Button(
                            onClick = onRunSearch,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JadxColors.AccentCyan,
                                contentColor = JadxColors.AccentCyanOn
                            ),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("btn_run_search")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.searchRunBtn, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ModalTabChip(strings.modeCode, state.searchMode == SearchMode.CODE, "sm_code") {
                            onModeChange(SearchMode.CODE)
                        }
                        ModalTabChip(strings.modeClass, state.searchMode == SearchMode.CLASS, "sm_class") {
                            onModeChange(SearchMode.CLASS)
                        }
                        ModalTabChip(strings.modeResources, state.searchMode == SearchMode.RESOURCES, "sm_res") {
                            onModeChange(SearchMode.RESOURCES)
                        }
                        ModalTabChip(strings.modeAll, state.searchMode == SearchMode.ALL, "sm_all") {
                            onModeChange(SearchMode.ALL)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onCaseSensitiveChange(!state.searchCaseSensitive) }
                        ) {
                            Checkbox(
                                checked = state.searchCaseSensitive,
                                onCheckedChange = onCaseSensitiveChange,
                                colors = CheckboxDefaults.colors(checkedColor = JadxColors.AccentCyan)
                            )
                            Text("Aa", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onRegexChange(!state.searchRegex) }
                        ) {
                            Checkbox(
                                checked = state.searchRegex,
                                onCheckedChange = onRegexChange,
                                colors = CheckboxDefaults.colors(checkedColor = JadxColors.AccentCyan)
                            )
                            Text("Regex", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (state.searchResults.isNotEmpty()) {
                            Text(
                                text = "${strings.searchResultsCount}: ${state.searchResults.size}${if (state.searchTruncated) "+" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = JadxColors.TextDim
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        when {
                            state.searchLoading -> Box(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = JadxColors.AccentCyan)
                            }
                            state.searchError != null -> Text(
                                text = state.searchError,
                                color = JadxColors.Red,
                                style = MaterialTheme.typography.bodySmall
                            )
                            state.searchResults.isEmpty() -> Text(
                                text = strings.noResultsFound,
                                color = JadxColors.TextDim,
                                style = MaterialTheme.typography.bodySmall
                            )
                            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(state.searchResults) { hit ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, JadxColors.Border, RoundedCornerShape(8.dp))
                                            .clickable { onOpenResult(hit.path, hit.line) },
                                        color = JadxColors.BgElevated
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = hit.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = JadxColors.AccentCyan,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = ":${hit.line}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = JadxColors.AccentCyan
                                                )
                                            }
                                            Text(
                                                text = hit.path,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = JadxColors.TextDim,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = hit.snippet,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.5.sp,
                                                color = JadxColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(top = 4.dp)
                                            )
                                        }
                                    }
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
fun RebuildApkModal(
    strings: AppStrings,
    state: MainUiState,
    onDismiss: () -> Unit,
    onStartRebuild: () -> Unit,
    onSaveRebuiltApk: () -> Unit,
    onShareOrInstallApk: () -> Unit
) {
    val mods = state.activeProject?.modifiedFiles.orEmpty()
    val job = state.rebuildJob

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 660.dp),
            shape = RoundedCornerShape(14.dp),
            color = JadxColors.BgPanel,
            border = androidx.compose.foundation.BorderStroke(1.dp, JadxColors.Border)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.rebuildModalTitle, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = strings.closeBtn, tint = JadxColors.TextDim)
                    }
                }
                HorizontalDivider(color = JadxColors.Border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.rebuildModalDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = JadxColors.TextDim
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp, max = 120.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(JadxColors.BgDeep)
                            .border(1.dp, JadxColors.Border, RoundedCornerShape(8.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        val txt = if (mods.isEmpty()) {
                            strings.noModifiedFiles
                        } else {
                            "${strings.modifiedFilesHeader} (${mods.size}):\n" + mods.joinToString("\n") { "• $it" }
                        }
                        Text(
                            text = txt,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            color = if (mods.isEmpty()) JadxColors.TextDim else JadxColors.TextPrimary
                        )
                    }

                    Button(
                        onClick = onStartRebuild,
                        enabled = job.status != JobStatus.RUNNING,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JadxColors.AccentCyan,
                            contentColor = JadxColors.AccentCyanOn
                        ),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_start_rebuild")
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.startRebuildBtn, fontWeight = FontWeight.SemiBold)
                    }

                    if (job.status != JobStatus.IDLE) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(JadxColors.BgDeep)
                                .border(1.dp, JadxColors.Border, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val title = when (job.status) {
                                JobStatus.DONE -> "${strings.rebuildSuccessMsg} (${job.elapsedSec}s)"
                                JobStatus.ERROR -> job.error ?: "Error"
                                else -> "${strings.rebuildingMsg} ${job.progress}%"
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (job.status == JobStatus.ERROR) JadxColors.Red else JadxColors.TextPrimary
                            )
                            LinearProgressIndicator(
                                progress = { (job.progress.coerceIn(0, 100)) / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (job.status == JobStatus.ERROR) JadxColors.Red else JadxColors.Green,
                                trackColor = JadxColors.BgElevated
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 140.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(JadxColors.BgEditor)
                                    .verticalScroll(rememberScrollState())
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = job.logs.joinToString("\n"),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = JadxColors.TextPrimary
                                )
                            }
                            if (job.status == JobStatus.DONE && job.outputApkPath != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onSaveRebuiltApk,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = JadxColors.AccentCyan,
                                            contentColor = JadxColors.AccentCyanOn
                                        ),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.saveRebuiltApkBtn, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = onShareOrInstallApk,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, JadxColors.AccentCyan),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = JadxColors.AccentCyan),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.installRebuiltApkBtn, fontSize = 12.sp)
                                    }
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
fun EngineSettingsModal(
    strings: AppStrings,
    state: MainUiState,
    onDismiss: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectMode: (EngineMode) -> Unit,
    onOpenTermux: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 600.dp),
            shape = RoundedCornerShape(14.dp),
            color = JadxColors.BgPanel,
            border = androidx.compose.foundation.BorderStroke(1.dp, JadxColors.Border)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.engineModalTitle, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = strings.closeBtn, tint = JadxColors.TextDim)
                    }
                }
                HorizontalDivider(color = JadxColors.Border)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Language Toggle Section
                    Text(
                        text = strings.languageLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = JadxColors.AccentCyan
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = state.language == lang
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .border(
                                        1.5.dp,
                                        if (selected) JadxColors.AccentCyan else JadxColors.Border,
                                        RoundedCornerShape(9.dp)
                                    )
                                    .clickable { onSelectLanguage(lang) }
                                    .testTag("lang_option_${lang.code}"),
                                color = if (selected) JadxColors.AccentBg else JadxColors.BgElevated
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = JadxColors.AccentCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (selected) JadxColors.AccentCyan else JadxColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Engine Modes
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                1.dp,
                                if (state.engineMode == EngineMode.STANDALONE) JadxColors.AccentCyan else JadxColors.Border,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectMode(EngineMode.STANDALONE) },
                        color = JadxColors.BgElevated
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = strings.standaloneModeTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = JadxColors.AccentCyan
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.standaloneModeDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = JadxColors.TextDim
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                1.dp,
                                if (state.engineMode == EngineMode.TERMUX) JadxColors.AccentCyan else JadxColors.Border,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectMode(EngineMode.TERMUX) },
                        color = JadxColors.BgElevated
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.termuxModeTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = JadxColors.TextPrimary
                                )
                                Text(
                                    text = if (state.termuxInstalled) strings.termuxDetected else strings.termuxNotInstalled,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.termuxInstalled) JadxColors.Green else JadxColors.TextDim
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.termuxModeDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = JadxColors.TextDim
                            )
                            if (state.termuxInstalled) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = onOpenTermux,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, JadxColors.Border)
                                ) {
                                    Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.openTermuxBtn, color = JadxColors.TextPrimary)
                                }
                            }
                        }
                    }

                    // Diagnostics
                    Text(
                        text = strings.diagnosticsLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = JadxColors.AccentCyan
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(JadxColors.BgEditor)
                            .border(1.dp, JadxColors.Border, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        val diag = buildString {
                            appendLine("JADX Core: v${state.jadxVersion} (7 input plugins)")
                            appendLine("CPU Cores: ${state.cpuCount} · ART Max Heap: ${state.maxHeapMb} MB")
                            append("Termux Server (127.0.0.1:8765): ${if (state.termuxServerAlive) "Online" else "Offline"}")
                            if (state.lastCrashSnippet.isNotBlank()) {
                                appendLine()
                                appendLine("--- Last Crash ---")
                                append(state.lastCrashSnippet)
                            }
                        }
                        Text(
                            text = diag,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = JadxColors.TextDim
                        )
                    }

                    // Developer Badge inside settings too
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(JadxColors.BgDeep)
                            .border(1.dp, JadxColors.Border, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_launcher_portrait_1798052523877),
                            contentDescription = strings.developerCredit,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(1.dp, JadxColors.AccentCyan, CircleShape)
                        )
                        Text(
                            text = strings.developerCredit,
                            style = MaterialTheme.typography.labelMedium,
                            color = JadxColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
