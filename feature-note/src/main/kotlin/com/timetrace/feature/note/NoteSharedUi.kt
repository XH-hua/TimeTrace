package com.timetrace.feature.note

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.FloatingSelectedPill
import com.timetrace.core.ui.components.rememberAppHaptics
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.NoteColorMarks
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.theme.panelColor
import com.timetrace.core.ui.theme.panelShape

@Composable
internal fun NoteCollection(
    notes: List<Note>,
    layout: NoteLayout,
    contentPadding: PaddingValues,
    firstLineAsTitle: Boolean,
    folderNameFor: (Note) -> String?,
    timeFor: (Note) -> Long,
    query: String = "",
    selectedIds: Set<String> = emptySet(),
    waterfallState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    listState: LazyListState = rememberLazyListState(),
    compactState: LazyListState = rememberLazyListState(),
    listModifier: Modifier = Modifier,
    onClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit
) {
    val motion = LocalMotion.current
    val modifier = Modifier.fillMaxSize().then(listModifier)
    val cardPadding = PaddingValues(
        start = 12.dp, end = 12.dp,
        top = contentPadding.calculateTopPadding(),
        bottom = contentPadding.calculateBottomPadding()
    )
    val card: @Composable (Note, Modifier) -> Unit = { note, itemModifier ->
        NoteCard(
            note = note,
            modifier = itemModifier,
            firstLineAsTitle = firstLineAsTitle,
            query = query,
            folderName = folderNameFor(note),
            time = timeFor(note),
            selected = note.id in selectedIds,
            onClick = { onClick(note) },
            onLongClick = { onLongClick(note) }
        )
    }
    when (layout) {
        NoteLayout.WATERFALL -> LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            state = waterfallState,
            modifier = modifier,
            contentPadding = cardPadding,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 10.dp
        ) {
            items(notes, key = { it.id }) { note ->
                card(note, Modifier.animateItem(
                    fadeInSpec = motion.tween(MotionDurations.BASE),
                    placementSpec = motion.itemPlacement,
                    fadeOutSpec = motion.tween(MotionDurations.FAST)
                ))
            }
        }
        NoteLayout.LIST -> LazyColumn(
            state = listState,
            modifier = modifier,
            contentPadding = cardPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(notes, key = { it.id }) { note ->
                card(note, Modifier.animateItem(
                    fadeInSpec = motion.tween(MotionDurations.BASE),
                    placementSpec = motion.itemPlacement,
                    fadeOutSpec = motion.tween(MotionDurations.FAST)
                ))
            }
        }
        NoteLayout.COMPACT -> LazyColumn(
            state = compactState,
            modifier = modifier,
            contentPadding = contentPadding
        ) {
            items(notes, key = { it.id }) { note ->
                NoteCompactRow(
                    modifier = Modifier.animateItem(
                        fadeInSpec = motion.tween(MotionDurations.BASE),
                        placementSpec = motion.itemPlacement,
                        fadeOutSpec = motion.tween(MotionDurations.FAST)
                    ),
                    note = note,
                    folderName = folderNameFor(note),
                    time = timeFor(note),
                    query = query,
                    selected = note.id in selectedIds,
                    onClick = { onClick(note) },
                    onLongClick = { onLongClick(note) }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
internal fun NoteTrashRow(
    note: Note,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    modifier: Modifier = Modifier,
    firstLineAsTitle: Boolean = false,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    NotePreviewRow(
        note = note,
        modifier = modifier,
        timestamp = note.deletedAt?.let { "删除于 " + TimeUtils.formatRelative(it) }.orEmpty(),
        firstLineAsTitle = firstLineAsTitle,
        selected = selected,
        onClick = onClick,
        onLongClick = onLongClick
    ) { accent ->
        if (selectionMode) {
            if (selected) Icon(Icons.Outlined.CheckCircle, contentDescription = "已选中", tint = accent)
        } else {
            IconButton(onClick = onRestore) {
                Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "恢复", tint = accent)
            }
            IconButton(onClick = onDeleteForever) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = "彻底删除", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
internal fun NotePreviewRow(
    note: Note,
    timestamp: String,
    modifier: Modifier = Modifier,
    firstLineAsTitle: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    actions: @Composable (Color) -> Unit
) {
    val shape = panelShape()
    val accent = LocalThemeAccent.current
    val cardBase = panelColor(elevated = true)
    val cardColor = accent.copy(alpha = if (selected) 0.15f else 0.045f).compositeOver(cardBase)
    val summary = notePreviewSummary(note, firstLineAsTitle)
    Surface(
        modifier = modifier.fillMaxWidth().clip(shape)
            .border(if (selected) 2.dp else 1.dp, accent.copy(alpha = if (selected) 0.85f else 0.08f), shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = shape,
        color = cardColor,
        tonalElevation = 0.dp
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (note.color.ordinal != 0) {
                    val mark = NoteColorMarks.getOrElse(note.color.ordinal) { NoteColorMarks.first() }
                    Box(Modifier.width(28.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(mark))
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    notePreviewTitle(note),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (summary.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(timestamp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            actions(accent)
        }
    }
}

internal fun trashSelectionActions(onRestore: () -> Unit, onDelete: () -> Unit) = listOf(
    SelectionAction("恢复", Icons.Outlined.RestoreFromTrash, onClick = onRestore),
    SelectionAction("彻底删除", Icons.Outlined.DeleteForever, destructive = true, onClick = onDelete)
)

@Composable
internal fun selectionBarReserve() = 88.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

internal fun Set<String>.toggleNote(id: String) = if (id in this) this - id else this + id

internal data class SegmentedOption<T>(val value: T, val label: String, val icon: ImageVector? = null)

@Composable
internal fun <T> GlassSegmentedSwitch(
    options: List<SegmentedOption<T>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val liquid = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS
    val colors = MaterialTheme.colorScheme
    val haptics = rememberAppHaptics()
    val gap = 4.dp
    val container = if (liquid) {
        // The 38 dp pill and the 24 dp outer corners share a center.
        Modifier.padding(5.dp)
    } else {
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceContainerLow)
            .padding(4.dp)
    }
    BoxWithConstraints(Modifier.fillMaxWidth().then(container)) {
        if (liquid) {
            val slot by animateFloatAsState(
                targetValue = options.indexOfFirst { it.value == selected }.toFloat(),
                animationSpec = LocalMotion.current.glassSelection(pressed = false, speed = 0.25f),
                label = "noteFilterSlot"
            )
            val width = (maxWidth - gap * (options.size - 1)) / options.size
            FloatingSelectedPill(
                modifier = Modifier.offset(x = (width + gap) * slot).width(width).height(38.dp),
                shape = CircleShape
            ) {}
        }
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            options.forEach { option ->
                val active = option.value == selected
                val content = when {
                    !active -> colors.onSurfaceVariant
                    liquid -> colors.onSurface
                    else -> colors.onSecondaryContainer
                }
                Row(
                    modifier = Modifier.weight(1f)
                        .then(if (liquid) Modifier.height(38.dp) else Modifier)
                        .clip(if (liquid) CircleShape else RoundedCornerShape(14.dp))
                        .background(if (!liquid && active) colors.secondaryContainer else Color.Transparent)
                        .selectable(selected = active, role = Role.Tab, onClick = {
                            if (liquid && !active) haptics.tick()
                            onSelect(option.value)
                        })
                        .padding(vertical = if (liquid) 0.dp else 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    option.icon?.let {
                        Icon(it, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(option.label, color = content, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
