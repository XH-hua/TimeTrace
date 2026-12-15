package com.timetrace.feature.note

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.ColorDot
import com.timetrace.core.ui.components.HighlightedText
import com.timetrace.core.ui.components.TagChip
import com.timetrace.core.ui.theme.NoteColorMarks
import com.timetrace.core.ui.theme.panelBorderColor
import com.timetrace.core.ui.theme.panelColor
import com.timetrace.core.ui.theme.panelShape

/** Staggered-grid memo card (瀑布流卡片). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: Note,
    modifier: Modifier = Modifier,
    query: String = "",
    /** Shown as a badge so a memo's folder is visible under 全部 too. */
    folderName: String? = null,
    /** Which timestamp to print; 设置 · 列表显示时间 decides. */
    time: Long = note.updatedAt,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val mark = NoteColorMarks.getOrElse(note.color.ordinal) { NoteColorMarks.first() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(panelShape())
            .border(1.dp, panelBorderColor(), panelShape())
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = panelShape(),
        color = panelColor(elevated = true),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (note.color.ordinal != 0) {
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(mark)
                )
                Spacer(Modifier.height(8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = note.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (note.isPinned) {
                    Spacer(Modifier.width(4.dp))
                    androidx.compose.material3.Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = "已置顶",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (note.summary.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                HighlightedText(
                    text = note.summary,
                    query = query,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            // The folder badge leads, so a memo's home is readable at a glance under 全部.
            val labels = buildList {
                folderName?.let { add(it) }
                addAll(note.tags.take(3).map { it.name })
            }
            if (labels.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    labels.forEach { label -> TagChip(text = label) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (note.color.ordinal != 0) {
                    ColorDot(color = mark, size = 6)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = TimeUtils.formatRelative(time),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Dense single-line row used by the 紧凑列表 layout. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCompactRow(
    note: Note,
    modifier: Modifier = Modifier,
    query: String = "",
    time: Long = note.updatedAt,
    /** Shown only while browsing 全部 / 未分类, same rule as [NoteCard]. */
    folderName: String? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val mark = NoteColorMarks.getOrElse(note.color.ordinal) { NoteColorMarks.first() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (note.color.ordinal != 0) {
            ColorDot(color = mark, size = 7)
            Spacer(Modifier.width(8.dp))
        }
        if (note.isPinned) {
            androidx.compose.material3.Icon(
                imageVector = Icons.Outlined.PushPin,
                contentDescription = "已置顶",
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(6.dp))
        }
        HighlightedText(
            text = note.displayTitle,
            query = query,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        folderName?.let {
            Spacer(Modifier.width(8.dp))
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 88.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = TimeUtils.formatRelative(time),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
