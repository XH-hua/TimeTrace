package com.timetrace.feature.note

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AppSnackbarHost
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.components.FloatingScaffold
import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.appTopBarColors
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.MotionDurations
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

    LaunchedEffect(Unit) { viewModel.messages.collect { snackbarHostState.showSnackbar(it) } }

    FloatingScaffold(
        topBar = {
            FloatingTopBar(
                title = { Text("归档") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = appTopBarColors()
            )
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        // Unarchiving the last memo leaves an empty page behind; without the fade that
        // reads as the screen breaking rather than as the archive being empty.
        Crossfade(
            targetState = notes.isEmpty(),
            animationSpec = motion.tween(MotionDurations.BASE),
            modifier = Modifier.fillMaxSize(),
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
                    contentPadding = PaddingValues(top = padding.calculateTopPadding() + 8.dp, bottom = 8.dp)
                ) {
                    items(notes, key = { it.id }) { note ->
                        Surface(
                            modifier = Modifier.animateItem(
                                fadeInSpec = motion.tween(MotionDurations.BASE),
                                placementSpec = motion.itemPlacement,
                                fadeOutSpec = motion.tween(MotionDurations.FAST)
                            ).padding(horizontal = 12.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clickable { onOpenNote(note.id) }
                                    .padding(start = 16.dp, end = 10.dp, top = 14.dp, bottom = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (note.summary.isNotBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = note.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "更新于 " + TimeUtils.formatRelative(note.updatedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = { viewModel.unarchive(note.id) },
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Icon(Icons.Outlined.Unarchive, contentDescription = "取消归档")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
