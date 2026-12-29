package com.timetrace.feature.note

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteTrashScreen(
    noteRepository: NoteRepository,
    onBack: () -> Unit
) {
    val viewModel = rememberViewModel { NoteTrashViewModel(noteRepository) }
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val motion = LocalMotion.current
    var confirmEmpty by remember { mutableStateOf(false) }
    val backdrop = rememberBackdropState()
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }
    var pendingDelete by remember { mutableStateOf(emptySet<String>()) }
    val selectionMode = selectedIds.isNotEmpty()
    val bottomReserve = if (selectionMode) selectionBarReserve() else 0.dp
    val clearSelection = { selectedIds = emptySet<String>() }
    BackHandler(enabled = selectionMode, onBack = clearSelection)
    LaunchedEffect(notes) {
        val visible = notes.mapTo(mutableSetOf()) { it.id }
        selectedIds = selectedIds intersect visible
        pendingDelete = pendingDelete intersect visible
    }

    LaunchedEffect(Unit) { viewModel.messages.collect { snackbarHostState.showSnackbar(it) } }

    FloatingScaffold(
        existingSource = backdrop,
        topBar = {
            FloatingTopBar(
                title = { Text("回收站") },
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
                }) else if (notes.isEmpty()) null else ({
                    IconButton(onClick = { confirmEmpty = true }) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = "清空回收站")
                    }
                }),
                colors = appTopBarColors()
            )
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            // Restoring the last note leaves an empty page behind; without a fade that reads
            // as the screen breaking rather than as the trash being empty.
            Crossfade(
                targetState = notes.isEmpty(),
                animationSpec = motion.tween(MotionDurations.BASE),
                modifier = Modifier.fillMaxSize().backdropSource(backdrop).tierPaper(),
                label = "trashBody"
            ) { empty ->
                if (empty) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(icon = Icons.Outlined.Delete, title = "回收站是空的")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(top = padding.calculateTopPadding() + 8.dp, bottom = 8.dp + bottomReserve)
                    ) {
                        items(notes, key = { it.id }) { note ->
                            NoteTrashRow(
                                note = note,
                                onRestore = { viewModel.restore(note.id) },
                                onDeleteForever = { pendingDelete = setOf(note.id) },
                                selected = note.id in selectedIds,
                                selectionMode = selectionMode,
                                onClick = { if (selectionMode) selectedIds = selectedIds.toggleNote(note.id) },
                                onLongClick = { selectedIds = selectedIds + note.id },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = motion.tween(MotionDurations.BASE),
                                    placementSpec = motion.itemPlacement,
                                    fadeOutSpec = motion.tween(MotionDurations.FAST)
                                ).padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
            if (selectionMode) {
                SelectionActionBar(
                    backdrop = backdrop,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    actions = trashSelectionActions(
                        onRestore = { viewModel.restore(selectedIds); clearSelection() },
                        onDelete = { pendingDelete = selectedIds }
                    )
                )
            }
        }
    }

    if (confirmEmpty) {
        ConfirmDialog(
            title = "清空回收站",
            message = "回收站中的 ${notes.size} 条备忘将被永久删除，无法恢复。",
            confirmLabel = "永久删除",
            onConfirm = { confirmEmpty = false; viewModel.emptyTrash() },
            onDismiss = { confirmEmpty = false }
        )
    }

    if (pendingDelete.isNotEmpty()) {
        val single = notes.singleOrNull { it.id in pendingDelete }
        val target = single?.let { "「${notePreviewTitle(it)}」" } ?: "所选 ${pendingDelete.size} 条备忘"
        ConfirmDialog(
            title = "彻底删除",
            message = "${target}将被永久删除，无法恢复。",
            confirmLabel = "彻底删除",
            onConfirm = {
                viewModel.deleteForever(pendingDelete)
                pendingDelete = emptySet()
                clearSelection()
            },
            onDismiss = { pendingDelete = emptySet() }
        )
    }
}
