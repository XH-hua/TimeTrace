package com.timetrace.feature.todo

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Priority
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.AppMessage
import com.timetrace.core.ui.components.AppSnackbarHost
import com.timetrace.core.ui.components.EmptyState
import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.FrostedFab
import com.timetrace.core.ui.components.LocalLiquidGlassFab
import com.timetrace.core.ui.components.LocalShellFab
import com.timetrace.core.ui.components.LocalShellFabClearance
import com.timetrace.core.ui.components.RegisterTabFab
import com.timetrace.core.ui.components.tabScroll
import com.timetrace.core.ui.theme.FrostedTopChrome
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.LocalVisualCapabilities
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.PriorityImportant
import com.timetrace.core.ui.theme.PriorityNormal
import com.timetrace.core.ui.theme.PriorityUrgent
import com.timetrace.core.ui.theme.barContainerColor
import com.timetrace.core.ui.theme.containerTopPadding
import com.timetrace.core.ui.theme.contentTopPadding
import com.timetrace.core.ui.theme.panelColor
import com.timetrace.core.ui.theme.panelShape
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.rememberTopChrome
import com.timetrace.core.ui.util.rememberViewModel

private fun priorityColor(priority: Priority) = when (priority) {
    Priority.NORMAL -> PriorityNormal
    Priority.IMPORTANT -> PriorityImportant
    Priority.URGENT -> PriorityUrgent
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoDayScreen(
    todoRepository: TodoRepository,
    onAddTodo: (Long) -> Unit,
    onEditTodo: (String) -> Unit,
    onStartFocus: (String) -> Unit
) {
    val feedback = com.timetrace.core.ui.components.rememberAppHaptics()
    val viewModel = rememberViewModel { TodoDayViewModel(todoRepository) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.messages.collectAsStateWithLifecycle()
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    val motion = LocalMotion.current
    val snackbarHostState = remember { SnackbarHostState() }
    // The navigation bar floats over this list; reserve room so nothing hides behind it.
    val bottomInset = LocalBottomBarInset.current
    val shellFab = LocalShellFab.current
    val fabClearance = if (shellFab) 16.dp + LocalShellFabClearance.current else 96.dp
    val addTodo = { onAddTodo(state.date) }
    RegisterTabFab("新建待办", action = addTodo)
    val listState = rememberLazyListState()
    val trackScroll = tabScroll(atTop = { state.total == 0 || (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) }) { animate ->
        if (state.total > 0) {
            if (animate) listState.animateScrollToItem(0) else listState.scrollToItem(0)
        }
    }

    // The chrome floats over the day, so it needs a recording that excludes itself. One
    // recording feeds both the bar and the FAB — the same single pass the memo page uses.
    val backdrop = rememberBackdropState()
    // Status bar + 64dp app bar + the day selector and the progress line, which are chrome
    // here: they stay put and the list slides under them.
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val chrome = rememberTopChrome(seedHeight = statusBarInset + 112.dp)
    // 液态玻璃 FAB samples the same recording as the chrome, so the recording must run
    // even on a flat tier; otherwise the button would have nothing behind it.
    val liquidFab = LocalLiquidGlassFab.current && LocalVisualCapabilities.current.liquidGlass

    LaunchedEffect(message) {
        message?.let {
            val result = snackbarHostState.showSnackbar(
                AppMessage(it.text, isError = it.isError, actionLabel = if (it.canUndo) "撤销" else null)
            )
            viewModel.consumeMessage(it)
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete()
        }
    }

    if (showCalendar) {
        TodoDatePickerDialog(
            initialDate = state.date,
            onSelect = {
                viewModel.selectDate(it)
                showCalendar = false
            },
            onDismiss = { showCalendar = false }
        )
    }

    Scaffold(
        // The chrome is drawn inside the content, not handed to the topBar slot: Material 3
        // paints that slot before its content, so the list would cover the bar. See
        // FrostedTopChrome.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (!shellFab) FrostedFab(
                state = backdrop,
                onClick = addTodo,
                modifier = Modifier.padding(bottom = bottomInset)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "新建待办")
            }
        },
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { insets ->
        Box(modifier = Modifier.fillMaxSize().padding(insets)) {
            FrostedTopChrome(
                state = chrome,
                backdrop = backdrop,
                forceRecording = liquidFab,
                bar = {
                    FloatingTopBar(
                        title = { Text("待办") },
                        actions = {
                            IconButton(onClick = { viewModel.rollOverOverdue() }) {
                                Icon(Icons.Outlined.Update, contentDescription = "顺延过期待办")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = chrome.barContainerColor()
                        )
                    )

                    com.timetrace.core.ui.components.FloatingBarGroup {
                        DaySelector(
                            date = state.date,
                            onShift = viewModel::shiftDay,
                            onPick = viewModel::selectDate,
                            onOpenCalendar = { showCalendar = true }
                        )

                        ProgressSummary(done = state.doneCount, total = state.total)
                    }
                }
            ) {
                if (state.total == 0) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(top = chrome.height),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            icon = Icons.Outlined.CheckCircle,
                            title = "今天有什么计划呢？",
                            subtitle = "点右下角「+」添加一条待办"
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().padding(top = chrome.containerTopPadding).then(trackScroll),
                        contentPadding = PaddingValues(
                            // The first row starts below the chrome; every row after it
                            // scrolls under the frost.
                            top = chrome.contentTopPadding + 8.dp,
                            bottom = fabClearance + bottomInset
                        )
                    ) {
                        items(state.active, key = { it.id }) { todo ->
                            SwipeableTodoRow(
                                // Ticking a todo moves it into 已完成, so the rows around it
                                // have to close the gap instead of jumping.
                                modifier = Modifier.animateItem(
                                    fadeInSpec = motion.tween(MotionDurations.BASE),
                                    placementSpec = motion.itemPlacement,
                                    fadeOutSpec = motion.tween(MotionDurations.FAST)
                                ),
                                todo = todo,
                                onClick = { onEditTodo(todo.id) },
                                onToggle = {
                                    viewModel.toggleDone(todo.id)
                                    feedback.tick()
                                },
                                onDelete = { viewModel.delete(todo.id) },
                                onStartFocus = { onStartFocus(todo.id) }
                            )
                        }

                        if (state.completed.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.toggleCompletedSection() }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "已完成 ${state.completed.size}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (state.completedCollapsed) Icons.Outlined.ExpandMore
                                        else Icons.Outlined.ExpandLess,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (!state.completedCollapsed) {
                                items(state.completed, key = { it.id }) { todo ->
                                    SwipeableTodoRow(
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = motion.tween(MotionDurations.BASE),
                                            placementSpec = motion.itemPlacement,
                                            fadeOutSpec = motion.tween(MotionDurations.FAST)
                                        ),
                                        todo = todo,
                                        onClick = { onEditTodo(todo.id) },
                                        onToggle = { viewModel.toggleDone(todo.id) },
                                        onDelete = { viewModel.delete(todo.id) },
                                        onStartFocus = { onStartFocus(todo.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DaySelector(
    date: Long,
    onShift: (Long) -> Unit,
    onPick: (Long) -> Unit,
    onOpenCalendar: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = { onShift(-1) }) {
            Icon(Icons.Outlined.ChevronLeft, contentDescription = "前一天")
        }
        val accent = LocalThemeAccent.current
        Row(
            modifier = Modifier.weight(1f)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.09f))
                .clickable(onClickLabel = "选择日期", onClick = onOpenCalendar)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = TimeUtils.describeDay(date),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(18.dp), tint = accent)
        }
        IconButton(onClick = { onShift(1) }) {
            Icon(Icons.Outlined.ChevronRight, contentDescription = "后一天")
        }
        if (date != TimeUtils.today()) {
            AccentTextButton(onClick = { onPick(TimeUtils.today()) }) { Text("今天") }
        }
    }
}

@Composable
private fun ProgressSummary(done: Int, total: Int) {
    if (total == 0) return
    val accent = LocalThemeAccent.current
    val motion = LocalMotion.current
    // The one piece of state in this app that changes on almost every tap, and it lives in
    // the chrome, so it is worth animating: a bar that slides reads as "one more done",
    // while the same bar snapping reads as the page redrawing.
    val fraction by animateFloatAsState(
        targetValue = done.toFloat() / total,
        animationSpec = motion.tween(MotionDurations.BASE),
        label = "todoProgress"
    )
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(
            text = "已完成 $done / $total",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(accent.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accent)
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTodoRow(
    todo: Todo,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onStartFocus: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> onToggle()
                SwipeToDismissBoxValue.EndToStart -> onDelete()
                else -> Unit
            }
            false // keep the row in place; the action itself is the feedback
        }
    )

    val accent = LocalThemeAccent.current
    val completeColor = accent.copy(alpha = 0.14f).compositeOver(panelColor(elevated = true))
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        backgroundContent = {
            // Reveal the action with the drag instead of parking it behind the row.
            //
            // It used to be painted at full strength all the time, which is fine while the
            // row above it is opaque. Under 毛玻璃 the row is translucent, so the
            // errorContainer and its clock icon bled straight through every todo — the
            // "play icon overlapping a clock icon" that showed up only in that tier.
            //
            // Keyed on dismissDirection rather than on progress: progress reports the
            // fraction towards the settled anchor, so it reads 1f when the row is at rest.
            val toggling = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val swiping = dismissState.dismissDirection != SwipeToDismissBoxValue.Settled
            val revealed by animateFloatAsState(
                targetValue = if (swiping) 1f else 0f,
                label = "swipeReveal"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(panelShape())
                    .background(
                        (if (toggling) completeColor
                        else MaterialTheme.colorScheme.errorContainer).copy(alpha = revealed)
                    )
                    .padding(horizontal = 20.dp),
                contentAlignment = if (toggling) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                if (revealed <= 0.01f) return@Box
                Icon(
                    imageVector = if (toggling) Icons.Outlined.CheckCircle else Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = if (toggling) accent
                    else MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        TodoRow(
            todo = todo,
            onClick = onClick,
            onToggle = onToggle,
            onStartFocus = onStartFocus
        )
    }
}

@Composable
private fun TodoRow(
    todo: Todo,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onStartFocus: () -> Unit
) {
    val accent = LocalThemeAccent.current
    val cardColor = accent.copy(alpha = if (todo.isDone) 0.02f else 0.045f)
        .compositeOver(panelColor(elevated = true))
    Surface(
        onClick = onClick,
        shape = panelShape(),
        color = cardColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (todo.priority == Priority.NORMAL) MaterialTheme.colorScheme.surfaceVariant
                        else priorityColor(todo.priority)
                    )
            )
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (todo.isDone) Icons.Outlined.CheckCircle
                    else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (todo.isDone) "标记未完成" else "标记完成",
                    tint = if (todo.isDone) accent
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (todo.isDone) TextDecoration.LineThrough else null,
                    color = if (todo.isDone) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                if (todo.note.isNotBlank()) {
                    Text(
                        text = todo.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val reminderAt = todo.reminderAt
                if (todo.reminderEnabled && reminderAt != null && !todo.isDone) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = accent
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = TimeUtils.formatDateTime(reminderAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
            }
            if (!todo.isDone) {
                IconButton(onClick = onStartFocus) {
                    Icon(
                        Icons.Outlined.PlayArrow,
                        contentDescription = "开始专注",
                        tint = accent
                    )
                }
            }
        }
    }
}
