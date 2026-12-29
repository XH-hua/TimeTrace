package com.timetrace.feature.note

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AppSnackbarHost
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.components.FloatingScaffold
import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.appTopBarColors
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.backdropSource
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.tierPaper
import com.timetrace.core.ui.util.rememberViewModel

/**
 * The one place archived memos can be seen again. Archiving hides a memo from every list
 * by writing a flag, so without this page that flag was a one-way door.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveScreen(
    noteRepository: NoteRepository,
    onOpenNote: (String) -> Unit,
    onBack: () -> Unit
) {
    val viewModel = rememberViewModel { ArchiveViewModel(noteRepository) }
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val motion = LocalMotion.current
    val backdrop = rememberBackdropState()
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    var pendingTrash by remember { mutableStateOf(emptySet<String>()) }
    val selectionMode = selectedIds.isNotEmpty()
    val bottomReserve = if (selectionMode) selectionBarReserve() else 0.dp
    val clearSelection = { selectedIds = emptySet<String>() }
    BackHandler(enabled = selectionMode, onBack = clearSelection)
    LaunchedEffect(notes) {
        val visible = notes.mapTo(mutableSetOf()) { it.id }
        selectedIds = selectedIds intersect visible
        pendingTrash = pendingTrash intersect visible
    }

    LaunchedEffect(Unit) { viewModel.messages.collect { snackbarHostState.showSnackbar(it) } }

    FloatingScaffold(
        existingSource = backdrop,
        topBar = {
            FloatingTopBar(
                title = { Text("归档") },
                navigationIcon = {
                    IconButton(onClick = if (selectionMode) clearSelection else onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = if (selectionMode) ({
                    Text(
                        "已选 ${selectedIds.size}",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(start = 16.dp, end = 4.dp)
                    )
                    IconButton(onClick = clearSelection) {
                        Icon(Icons.Outlined.Close, contentDescription = "退出多选")
                    }
                }) else null,
                colors = appTopBarColors()
            )
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            // Unarchiving the last memo leaves an empty page behind; without the fade that
            // reads as the screen breaking rather than as the archive being empty.
            Crossfade(
                targetState = notes.isEmpty(),
                animationSpec = motion.tween(MotionDurations.BASE),
                modifier = Modifier.fillMaxSize().backdropSource(backdrop).tierPaper(),
                label = "archiveBody"
            ) { empty ->
                if (empty) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(icon = Icons.Outlined.Archive, title = "没有归档的备忘")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = padding.calculateTopPadding() + 8.dp, bottom = 8.dp + bottomReserve)
                    ) {
                        items(notes, key = { it.id }) { note ->
                            val selected = note.id in selectedIds
                            NotePreviewRow(
                                note = note,
                                timestamp = "更新于 " + TimeUtils.formatRelative(note.updatedAt),
                                selected = selected,
                                onClick = {
                                    if (selectionMode) selectedIds = selectedIds.toggleNote(note.id)
                                    else onOpenNote(note.id)
                                },
                                onLongClick = { selectedIds = selectedIds + note.id },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = motion.tween(MotionDurations.BASE),
                                    placementSpec = motion.itemPlacement,
                                    fadeOutSpec = motion.tween(MotionDurations.FAST)
                                ).padding(horizontal = 12.dp)
                            ) { accent ->
                                if (selectionMode) {
                                    if (selected) Icon(Icons.Outlined.CheckCircle, contentDescription = "已选中", tint = accent)
                                } else {
                                    IconButton(onClick = { viewModel.unarchive(note.id) }) {
                                        Icon(Icons.Outlined.Unarchive, contentDescription = "取消归档", tint = accent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (selectionMode) {
                SelectionActionBar(
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    actions = listOf(
                        SelectionAction("取消归档", Icons.Outlined.Unarchive) {
                            viewModel.unarchive(selectedIds)
                            clearSelection()
                        },
                        SelectionAction("删除", Icons.Outlined.Delete, destructive = true) {
                            pendingTrash = selectedIds
                        }
                    )
                )
            }
        }
    }

    if (pendingTrash.isNotEmpty()) {
        val single = notes.singleOrNull { it.id in pendingTrash }
        val target = single?.let { "「${notePreviewTitle(it)}」" } ?: "所选 ${pendingTrash.size} 条备忘"
        ConfirmDialog(
            title = "移入回收站",
            message = "将${target}移入回收站？",
            confirmLabel = "移入回收站",
            onConfirm = {
                viewModel.moveToTrash(pendingTrash)
                pendingTrash = emptySet()
                clearSelection()
            },
            onDismiss = { pendingTrash = emptySet() }
        )
    }
}
