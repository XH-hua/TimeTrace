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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.ColorDot
import com.timetrace.core.ui.components.HighlightedText
import com.timetrace.core.ui.components.TagChip
import com.timetrace.core.ui.theme.NoteColorMarks
import com.timetrace.core.ui.theme.panelColor
import com.timetrace.core.ui.theme.panelShape
import com.timetrace.core.ui.theme.LocalThemeAccent

private val previewCheckPrefix = Regex("""^- \[([ xX])](?: |$)""")

internal fun formatPreviewLine(line: String): String? {
    val trimmed = line.trim()
    if (trimmed.isEmpty() || trimmed == "---") return null
    previewCheckPrefix.find(trimmed)?.let { match ->
        val mark = if (match.groupValues[1] != " ") "☑" else "☐"
        val body = trimmed.drop(match.value.length).trim()
        return if (body.isEmpty()) mark else "$mark $body"
    }
    if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
        val body = trimmed.drop(2).trim()
        return if (body.isEmpty()) null else "• $body"
    }
    return trimmed
}

internal fun notePreviewTitle(note: Note): String {
    if (note.title.isNotBlank()) return note.title
    return note.content.lineSequence()
        .mapNotNull(::formatPreviewLine)
        .firstOrNull()
        ?.take(40)
        ?.ifBlank { null }
        ?: "无标题"
}

internal fun notePreviewSummary(note: Note, firstLineAsTitle: Boolean): String {
    val lines = note.content.lineSequence().mapNotNull(::formatPreviewLine)
    return if (firstLineAsTitle && note.title.isEmpty()) {
        lines.drop(1).firstOrNull().orEmpty()
    } else {
        val trimmedTitle = note.title.trim()
        lines.firstOrNull { it != trimmedTitle }.orEmpty()
    }
}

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
    selected: Boolean = false,
    firstLineAsTitle: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val summary = notePreviewSummary(note, firstLineAsTitle)
    val displayTitle = notePreviewTitle(note)
    val mark = NoteColorMarks.getOrElse(note.color.ordinal) { NoteColorMarks.first() }
    val accent = LocalThemeAccent.current
    val cardBase = panelColor(elevated = true)
    val cardColor = accent.copy(alpha = if (selected) 0.15f else 0.045f).compositeOver(cardBase)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(panelShape())
            .border(if (selected) 2.dp else 1.dp, accent.copy(alpha = if (selected) 0.85f else 0.08f), panelShape())
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = panelShape(),
        color = cardColor,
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
                    text = displayTitle,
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
                if (selected) {
                    Spacer(Modifier.width(4.dp))
                    androidx.compose.material3.Icon(Icons.Outlined.CheckCircle, contentDescription = "已选中", tint = accent)
                }
            }
            if (summary.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                HighlightedText(
                    text = summary,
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
            Text(
                text = TimeUtils.formatRelative(time),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
    selected: Boolean = false,
    /** Shown only while browsing 全部 / 未分类, same rule as [NoteCard]. */
    folderName: String? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val mark = NoteColorMarks.getOrElse(note.color.ordinal) { NoteColorMarks.first() }
    val accent = LocalThemeAccent.current
    val rowShape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape)
            .then(if (selected) Modifier.border(1.5.dp, accent, rowShape).background(accent.copy(alpha = 0.12f)) else Modifier)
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
        if (selected) {
            androidx.compose.material3.Icon(Icons.Outlined.CheckCircle, contentDescription = "已选中", tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        HighlightedText(
            text = notePreviewTitle(note),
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
