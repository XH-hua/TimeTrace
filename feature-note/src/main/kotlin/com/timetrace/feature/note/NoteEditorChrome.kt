package com.timetrace.feature.note

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.graphics.Color
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.theme.KyantGlassRole
import com.timetrace.core.ui.theme.KyantGlassSurface
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.LocalVisualCapabilities
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.theme.backdropSource
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.panelColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.ui.theme.NoteColorMarks

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun noteEditorBarColors() = TopAppBarDefaults.topAppBarColors(
    containerColor = Color.Transparent,
    scrolledContainerColor = Color.Transparent
)

@Composable
internal fun NoteEditorCapsule(
    modifier: Modifier = Modifier,
    liveBackdrop: BackdropState? = null,
    content: @Composable () -> Unit
) {
    val liquid = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS &&
        LocalVisualCapabilities.current.liquidGlass
    Box(modifier, contentAlignment = Alignment.Center) {
        if (liquid) {
            // Private editor and other callers still sample theme paper only.
            val source = liveBackdrop ?: rememberBackdropState()
            if (liveBackdrop == null) {
                val surface = MaterialTheme.colorScheme.surface.copy(alpha = 1f)
                Box(Modifier.matchParentSize().backdropSource(source).background(surface, CircleShape))
            }
            KyantGlassSurface(source, CircleShape, KyantGlassRole.CHROME, Modifier.matchParentSize(),
                showFixedEdgeLight = true)
        } else {
            Box(Modifier.matchParentSize().background(panelColor(elevated = true), CircleShape))
        }
        content()
    }
}

/** Shared footer for public and private editors: location on the left, filtered character count on the right. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun NoteEditorFooter(
    folderName: String?,
    title: String,
    content: String,
    enabled: Boolean,
    onChooseFolder: () -> Unit
) {
    if (WindowInsets.isImeVisible) return
    val count = (title + content).count(Char::isLetterOrDigit)
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).padding(end = 12.dp)) {
            NoteEditorCapsule {
                Row(
                    modifier = Modifier.clip(CircleShape)
                        .clickable(enabled = enabled, onClick = onChooseFolder)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = folderName?.let { "文件夹：$it" } ?: if (enabled) "未分类 · 选择文件夹" else "未分类",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Text("$count 字", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val NoteColorLabels = listOf("无颜色", "红色", "橙色", "黄色", "绿色", "蓝色", "紫色")

@Composable
fun NoteColorPickerRow(current: NoteColor, onPick: (NoteColor) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NoteColor.entries.forEachIndexed { index, option ->
            val mark = NoteColorMarks.getOrElse(index) { NoteColorMarks.first() }
            val selected = option == current
            val label = NoteColorLabels.getOrElse(index) { "颜色 $index" }
            Box(
                modifier = Modifier.size(if (selected) 26.dp else 22.dp).clip(CircleShape)
                    .background(if (index == 0) MaterialTheme.colorScheme.surfaceVariant else mark)
                    .clickable(onClickLabel = label) { onPick(option) }
                    .semantics { contentDescription = label; this.selected = selected },
                contentAlignment = Alignment.Center
            ) {
                if (index == 0) Icon(Icons.Outlined.Close, contentDescription = "无颜色",
                    modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
