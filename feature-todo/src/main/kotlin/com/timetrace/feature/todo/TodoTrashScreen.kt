package com.timetrace.feature.todo

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AppSnackbarHost
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.components.FloatingScaffold
import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.appTopBarColors
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.panelColor
import com.timetrace.core.ui.theme.panelShape
import com.timetrace.core.ui.util.rememberViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoTrashScreen(
    todoRepository: TodoRepository,
    onBack: () -> Unit
) {
    val viewModel = rememberViewModel { TodoTrashViewModel(todoRepository) }
    val todos by viewModel.todos.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val motion = LocalMotion.current
    var confirmEmpty by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Todo?>(null) }

    LaunchedEffect(Unit) { viewModel.messages.collect { snackbarHostState.showSnackbar(it) } }

    FloatingScaffold(
        topBar = {
            FloatingTopBar(
                title = { Text("待办回收站") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = if (todos.isEmpty()) null else ({
                    IconButton(onClick = { confirmEmpty = true }) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = "清空回收站")
                    }
                }),
                colors = appTopBarColors()
            )
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { padding ->
        // Restoring or purging the last todo leaves an empty page behind; without a fade
        // that reads as the screen breaking rather than as the trash being empty.
        Crossfade(
            targetState = todos.isEmpty(),
            animationSpec = motion.tween(MotionDurations.BASE),
            modifier = Modifier.fillMaxSize(),
            label = "todoTrashBody"
        ) { empty ->
            if (empty) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(icon = Icons.Outlined.Delete, title = "回收站是空的")
                }
            } else {
                val accent = LocalThemeAccent.current
                val cardColor = accent.copy(alpha = 0.045f).compositeOver(panelColor(elevated = true))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 8.dp)
                ) {
                    items(todos, key = { it.id }) { todo ->
                        Surface(
                            shape = panelShape(),
                            color = cardColor,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.08f)),
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = motion.tween(MotionDurations.BASE),
                                    placementSpec = motion.itemPlacement,
                                    fadeOutSpec = motion.tween(MotionDurations.FAST)
                                )
                                .padding(horizontal = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = todo.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "删除于 " + TimeUtils.formatDateTime(todo.deletedAt ?: todo.updatedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.restore(todo.id) }) {
                                    Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "恢复", tint = accent)
                                }
                                IconButton(onClick = { pendingDelete = todo }) {
                                    Icon(
                                        Icons.Outlined.DeleteForever,
                                        contentDescription = "彻底删除",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        ConfirmDialog(
            title = "清空回收站",
            message = "回收站中的 ${todos.size} 条待办将被永久删除，无法恢复。",
            confirmLabel = "永久删除",
            onConfirm = { confirmEmpty = false; viewModel.emptyTrash() },
            onDismiss = { confirmEmpty = false }
        )
    }

    pendingDelete?.let { todo ->
        ConfirmDialog(
            title = "永久删除",
            message = "「${todo.title.ifEmpty { "未命名待办" }}」将被永久删除，无法恢复。",
            confirmLabel = "永久删除",
            onConfirm = { viewModel.deleteForever(todo.id); pendingDelete = null },
            onDismiss = { pendingDelete = null }
        )
    }
}
