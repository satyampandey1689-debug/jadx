package com.jadxmobile.app.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jadxmobile.app.model.ProjectInfo
import com.jadxmobile.app.model.TreeNode
import com.jadxmobile.app.ui.i18n.AppStrings
import com.jadxmobile.app.ui.theme.JadxColors

private data class FlattenedTreeRow(
    val node: TreeNode,
    val depth: Int,
    val isExpanded: Boolean,
    val isLoading: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PackageTreePane(
    strings: AppStrings,
    project: ProjectInfo?,
    collapsePackages: Boolean,
    treeCache: Map<String, List<TreeNode>>,
    expandedDirs: Set<String>,
    loadingDirs: Set<String>,
    activeFilePath: String?,
    onOpenManifest: () -> Unit,
    onToggleCollapsePackages: () -> Unit,
    onExportZip: () -> Unit,
    onOpenRebuild: () -> Unit,
    onToggleDir: (String) -> Unit,
    onOpenFile: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val flattened = remember(treeCache, expandedDirs, loadingDirs) {
        buildList {
            fun walk(parentPath: String, depth: Int) {
                val children = treeCache[parentPath].orEmpty()
                for (child in children) {
                    val expanded = child.isDirectory && expandedDirs.contains(child.path)
                    val loading = child.isDirectory && loadingDirs.contains(child.path)
                    add(FlattenedTreeRow(child, depth, expanded, loading))
                    if (expanded) {
                        walk(child.path, depth + 1)
                    }
                }
            }
            walk("", 0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(JadxColors.BgPanel)
    ) {
        // Quick action toolbar
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TreeActionChip(
                label = strings.manifestBtn,
                enabled = project?.manifestPath != null,
                active = false,
                primary = false,
                testTag = "btn_manifest",
                onClick = onOpenManifest
            )
            TreeActionChip(
                label = strings.packagesBtn,
                enabled = true,
                active = collapsePackages,
                primary = false,
                testTag = "btn_collapse_packages",
                onClick = onToggleCollapsePackages
            )
            TreeActionChip(
                label = strings.exportZipBtn,
                enabled = project != null,
                active = false,
                primary = false,
                testTag = "btn_export_zip",
                onClick = onExportZip
            )
            TreeActionChip(
                label = strings.rebuildApkBtn,
                icon = Icons.Filled.Build,
                enabled = project != null,
                active = false,
                primary = true,
                testTag = "btn_rebuild_apk",
                onClick = onOpenRebuild
            )
        }

        HorizontalDivider(color = JadxColors.Border, thickness = 1.dp)

        if (project == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(16.dp),
                contentAlignment = Alignment.TopStart
            ) {
                Text(
                    text = strings.treeEmptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = JadxColors.TextDim
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                items(flattened, key = { it.node.path }) { row ->
                    val isSelected = !row.node.isDirectory && row.node.path == activeFilePath
                    TreeNodeRow(
                        row = row,
                        isSelected = isSelected,
                        onClick = {
                            if (row.node.isDirectory) {
                                onToggleDir(row.node.path)
                            } else {
                                onOpenFile(row.node.path)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TreeActionChip(
    label: String,
    enabled: Boolean,
    active: Boolean,
    primary: Boolean,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    val bg = when {
        primary && enabled -> JadxColors.AccentCyan
        active -> JadxColors.AccentBg
        else -> JadxColors.BgElevated
    }
    val fg = when {
        primary && enabled -> JadxColors.AccentCyanOn
        !enabled -> JadxColors.TextDim.copy(alpha = 0.45f)
        active -> JadxColors.AccentCyan
        else -> JadxColors.TextPrimary
    }
    val border = when {
        primary && enabled -> JadxColors.AccentCyan
        active -> JadxColors.AccentCyan
        else -> JadxColors.Border
    }

    Surface(
        modifier = Modifier
            .testTag(testTag)
            .height(36.dp)
            .clip(RoundedCornerShape(7.dp))
            .border(1.dp, border, RoundedCornerShape(7.dp))
            .clickable(enabled = enabled, onClick = onClick),
        color = bg,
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
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Medium,
                color = fg
            )
        }
    }
}

@Composable
private fun TreeNodeRow(
    row: FlattenedTreeRow,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val node = row.node
    val indent = (row.depth * 14).dp
    val bg = if (isSelected) JadxColors.AccentBg else Color.Transparent
    val textColor = if (isSelected) JadxColors.AccentCyan else JadxColors.TextPrimary

    val icon = when {
        node.isDirectory && row.isExpanded -> Icons.Filled.FolderOpen
        node.isDirectory -> Icons.Filled.Folder
        node.extension in setOf(".java", ".kt", ".smali", ".aidl") -> Icons.Filled.Code
        node.extension in setOf(".png", ".jpg", ".jpeg", ".webp", ".gif", ".svg") -> Icons.Filled.Image
        node.extension == ".json" -> Icons.Filled.Layers
        node.extension in setOf(".zip", ".jar", ".apk") -> Icons.Filled.FolderZip
        else -> Icons.Filled.Description
    }

    val iconTint = when {
        node.isDirectory -> JadxColors.Yellow
        node.extension == ".java" -> JadxColors.Orange
        node.extension == ".kt" -> JadxColors.Purple
        node.extension == ".smali" -> JadxColors.AccentCyan
        node.extension == ".xml" -> JadxColors.Green
        node.extension in setOf(".png", ".jpg", ".jpeg", ".webp", ".gif", ".svg") -> JadxColors.AccentCyan
        else -> JadxColors.TextDim
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(start = 6.dp + indent, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (node.isDirectory) {
            Icon(
                imageVector = if (row.isExpanded) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = JadxColors.TextDim,
                modifier = Modifier.size(16.dp)
            )
        } else {
            Spacer(modifier = Modifier.width(16.dp))
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (row.isLoading) "${node.name} ..." else node.name,
            style = MaterialTheme.typography.bodySmall,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
