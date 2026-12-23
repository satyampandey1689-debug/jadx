package com.jadxmobile.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jadxmobile.app.R
import com.jadxmobile.app.model.FileContent
import com.jadxmobile.app.model.OpenTab
import com.jadxmobile.app.model.ProjectInfo
import com.jadxmobile.app.ui.i18n.AppStrings
import com.jadxmobile.app.ui.theme.JadxColors
import com.jadxmobile.app.ui.theme.JetBrainsMonoFontFamily
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodeEditorPane(
    strings: AppStrings,
    activeProject: ProjectInfo?,
    tabs: List<OpenTab>,
    activeTab: OpenTab?,
    isEditing: Boolean,
    editBuffer: String,
    fontSizeSp: Int,
    wrapLines: Boolean,
    inFileQuery: String,
    onActivateTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onInFileQueryChange: (String) -> Unit,
    onStartEdit: () -> Unit,
    onEditBufferChange: (String) -> Unit,
    onSaveEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onOpenSmali: () -> Unit,
    onFontDec: () -> Unit,
    onFontInc: () -> Unit,
    onToggleWrap: () -> Unit,
    onCopyContent: () -> Unit,
    onOpenProjectsModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JadxColors.BgDeep)
    ) {
        // Open File Tabs Strip
        if (tabs.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(JadxColors.BgPanel)
            ) {
                items(tabs, key = { it.path }) { tab ->
                    val isActive = tab.path == activeTab?.path
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .background(if (isActive) JadxColors.BgDeep else JadxColors.BgPanel)
                            .clickable { onActivateTab(tab.path) }
                            .then(
                                if (isActive) {
                                    Modifier.border(
                                        width = 0.dp,
                                        color = Color.Transparent
                                    )
                                } else Modifier
                            )
                            .padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = tab.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isActive) JadxColors.TextPrimary else JadxColors.TextDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .height(2.dp)
                                        .width(24.dp)
                                        .background(JadxColors.AccentCyan)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onCloseTab(tab.path) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close tab ${tab.name}",
                                tint = JadxColors.TextDim,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(JadxColors.Border)
                    )
                }
            }
            HorizontalDivider(color = JadxColors.Border, thickness = 1.dp)
        }

        if (activeTab == null) {
            EmptyWorkspaceHero(
                strings = strings,
                hasProject = activeProject != null,
                onOpenProjectsModal = onOpenProjectsModal,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
            return
        }

        val content = activeTab.content
        val isText = content is FileContent.Text

        // File Toolbar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(JadxColors.BgElevated)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val pathLabel = when (content) {
                    is FileContent.Text -> "${content.path} (${formatSize(content.sizeBytes)})"
                    is FileContent.Image -> "${content.path} (${formatSize(content.sizeBytes)})"
                    is FileContent.Binary -> "${content.path} (${formatSize(content.sizeBytes)})"
                }
                Text(
                    text = pathLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = JadxColors.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isText) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isEditing) {
                        Box(
                            modifier = Modifier
                                .width(136.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(JadxColors.BgDeep)
                                .border(1.dp, JadxColors.Border, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inFileQuery.isEmpty()) {
                                Text(
                                    text = strings.findInFileHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JadxColors.TextDim,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = inFileQuery,
                                onValueChange = onInFileQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = JadxColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                cursorBrush = SolidColor(JadxColors.AccentCyan),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("in_file_find_input")
                            )
                        }

                        ToolbarMiniButton(
                            label = strings.editBtn,
                            icon = Icons.Filled.Edit,
                            testTag = "btn_edit_file",
                            onClick = onStartEdit
                        )

                        if (content.path.startsWith("sources/") && content.extension == ".java") {
                            ToolbarMiniButton(
                                label = strings.smaliBtn,
                                active = false,
                                primary = false,
                                testTag = "btn_open_smali",
                                onClick = onOpenSmali
                            )
                        }
                    } else {
                        ToolbarMiniButton(
                            label = strings.saveBtn,
                            icon = Icons.Filled.Save,
                            primary = true,
                            testTag = "btn_save_file",
                            onClick = onSaveEdit
                        )
                        ToolbarMiniButton(
                            label = strings.cancelBtn,
                            testTag = "btn_cancel_edit",
                            onClick = onCancelEdit
                        )
                    }

                    ToolbarMiniButton(label = "A-", testTag = "btn_font_dec", onClick = onFontDec)
                    ToolbarMiniButton(label = "A+", testTag = "btn_font_inc", onClick = onFontInc)
                    ToolbarMiniButton(
                        label = strings.wrapBtn,
                        active = wrapLines,
                        testTag = "btn_wrap_lines",
                        onClick = onToggleWrap
                    )
                    ToolbarMiniButton(
                        label = strings.copyBtn,
                        icon = Icons.Filled.ContentCopy,
                        testTag = "btn_copy_code",
                        onClick = onCopyContent
                    )
                }
            }
        }

        HorizontalDivider(color = JadxColors.Border, thickness = 1.dp)

        // Content Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (content) {
                is FileContent.Image -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(JadxColors.BgPanel)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AsyncImage(
                            model = File(content.absolutePath),
                            contentDescription = content.name,
                            modifier = Modifier
                                .size(220.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, JadxColors.Border, RoundedCornerShape(10.dp))
                                .background(JadxColors.BgElevated),
                            contentScale = ContentScale.Fit
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "${content.name} · ${formatSize(content.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = JadxColors.TextDim
                        )
                    }
                }

                is FileContent.Binary -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = strings.binaryTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = JadxColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${content.path} (${formatSize(content.sizeBytes)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = JadxColors.TextDim,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is FileContent.Text -> {
                    if (isEditing) {
                        val scrollState = rememberScrollState()
                        BasicTextField(
                            value = editBuffer,
                            onValueChange = onEditBufferChange,
                            textStyle = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.48f).sp,
                                color = JadxColors.TextPrimary
                            ),
                            cursorBrush = SolidColor(JadxColors.AccentCyan),
                            modifier = Modifier
                                .fillMaxSize()
                                .background(JadxColors.BgEditor)
                                .verticalScroll(scrollState)
                                .padding(12.dp)
                                .testTag("code_editor_textfield")
                        )
                    } else {
                        HighlightedCodeView(
                            text = content.content,
                            extension = content.extension,
                            truncated = content.truncated,
                            truncatedBanner = strings.truncatedBanner,
                            targetLine = activeTab.targetLine,
                            inFileQuery = inFileQuery,
                            fontSizeSp = fontSizeSp,
                            wrapLines = wrapLines
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightedCodeView(
    text: String,
    extension: String,
    truncated: Boolean,
    truncatedBanner: String,
    targetLine: Int,
    inFileQuery: String,
    fontSizeSp: Int,
    wrapLines: Boolean
) {
    val lines = remember(text) { text.split(Regex("\\r?\\n")) }
    val listState = rememberLazyListState()
    val hScrollState = rememberScrollState()
    val qLower = inFileQuery.trim().lowercase()

    val firstFindIdx = remember(lines, qLower) {
        if (qLower.isEmpty()) -1
        else lines.indexOfFirst { it.lowercase().contains(qLower) }
    }

    LaunchedEffect(targetLine, text) {
        if (targetLine > 1 && targetLine <= lines.size) {
            listState.scrollToItem((targetLine - 3).coerceAtLeast(0))
        }
    }

    LaunchedEffect(firstFindIdx) {
        if (firstFindIdx >= 0) {
            listState.scrollToItem((firstFindIdx - 3).coerceAtLeast(0))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (truncated) {
            Text(
                text = truncatedBanner,
                style = MaterialTheme.typography.bodySmall,
                color = JadxColors.Yellow,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0x1FFACC15))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        val lineHeightSp = (fontSizeSp * 1.48f).sp
        val rowMod = if (wrapLines) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .fillMaxWidth()
                .horizontalScroll(hScrollState)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(JadxColors.BgDeep)
        ) {
            itemsIndexed(lines) { index, rawLine ->
                val lineNo = index + 1
                val isTarget = targetLine > 1 && targetLine == lineNo
                val isFindHit = qLower.isNotEmpty() && rawLine.lowercase().contains(qLower)
                val rowBg = when {
                    isTarget -> JadxColors.LineHighlight
                    isFindHit -> JadxColors.FindHighlight
                    else -> Color.Transparent
                }
                val highlighted = remember(rawLine, extension) {
                    SyntaxHighlighter.highlightLine(rawLine, extension)
                }

                Row(
                    modifier = rowMod
                        .background(rowBg)
                        .padding(vertical = 1.dp)
                ) {
                    Text(
                        text = lineNo.toString(),
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp,
                            color = JadxColors.TextGutter,
                            textAlign = TextAlign.End
                        ),
                        modifier = Modifier
                            .widthIn(min = 44.dp)
                            .background(JadxColors.BgGutter)
                            .padding(start = 6.dp, end = 10.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height((fontSizeSp * 1.55f).dp)
                            .background(JadxColors.GutterBorder)
                    )
                    Text(
                        text = highlighted,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = fontSizeSp.sp,
                            lineHeight = lineHeightSp,
                            color = JadxColors.TextPrimary
                        ),
                        softWrap = wrapLines,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyWorkspaceHero(
    strings: AppStrings,
    hasProject: Boolean,
    onOpenProjectsModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!hasProject) {
            Image(
                painter = painterResource(id = R.drawable.img_launcher_portrait_1798052523877),
                contentDescription = strings.appTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .border(2.dp, JadxColors.AccentCyan, CircleShape)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = strings.emptyHeroTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = JadxColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.emptyHeroDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = JadxColors.TextDim,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onOpenProjectsModal,
                colors = ButtonDefaults.buttonColors(
                    containerColor = JadxColors.AccentCyan,
                    contentColor = JadxColors.AccentCyanOn
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("btn_hero_open_apk")
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.emptyHeroAction,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Text(
                text = strings.noOpenFiles,
                style = MaterialTheme.typography.bodyMedium,
                color = JadxColors.TextDim,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ToolbarMiniButton(
    label: String,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    active: Boolean = false,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        primary -> JadxColors.AccentCyan
        active -> JadxColors.AccentBg
        else -> JadxColors.BgPanel
    }
    val fg = when {
        primary -> JadxColors.AccentCyanOn
        active -> JadxColors.AccentCyan
        else -> JadxColors.TextPrimary
    }
    val border = when {
        primary || active -> JadxColors.AccentCyan
        else -> JadxColors.Border
    }

    Surface(
        modifier = Modifier
            .testTag(testTag)
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

fun formatSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    if (bytes < 1024L * 1024L) return String.format("%.1f KB", bytes / 1024.0)
    return String.format("%.2f MB", bytes / (1024.0 * 1024.0))
}
