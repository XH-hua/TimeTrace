package com.timetrace.feature.focus

import com.timetrace.core.ui.components.FloatingTopBar
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.timetrace.core.ui.components.tabScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import com.timetrace.core.ui.components.AccentFilterChip as FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import com.timetrace.core.ui.components.AppSnackbarHost
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.FocusKind
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.FocusRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.RingProgress
import com.timetrace.core.ui.theme.FrostedTopChrome
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.MotionEasing
import com.timetrace.core.ui.theme.barContainerColor
import com.timetrace.core.ui.theme.containerTopPadding
import com.timetrace.core.ui.theme.contentTopPadding
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.rememberTopChrome
import com.timetrace.core.ui.components.SectionHeader
import com.timetrace.core.ui.util.rememberViewModel

private val durationChoices = listOf(15, 25, 45, 60)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    todoRepository: TodoRepository,
    focusRepository: FocusRepository,
    settingsRepository: SettingsRepository,
    preselectedTodoId: String?,
    onConsumePreselection: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val viewModel = rememberViewModel {
        FocusViewModel(todoRepository, focusRepository, settingsRepository)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val timer = state.timer
    val context = LocalContext.current
    val motion = LocalMotion.current
    val snackbarHostState = remember { SnackbarHostState() }

    // The chrome floats over the page, so it needs a recording that excludes itself.
    val backdrop = rememberBackdropState()
    // Status bar + the 64dp app bar, which is all the chrome this page has.
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val chrome = rememberTopChrome(seedHeight = statusBarInset + 64.dp)

    var selectedTodoId by remember { mutableStateOf<String?>(preselectedTodoId) }
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var taskPickerOpen by remember { mutableStateOf(false) }
    var confirmAbandon by remember { mutableStateOf(false) }
    val feedback = com.timetrace.core.ui.components.rememberAppHaptics()
    var lastRounds by remember { mutableIntStateOf(timer.completedRounds) }
    var customDialogOpen by remember { mutableStateOf(false) }
    var durationSeeded by remember { mutableStateOf(false) }

    // 设置 · 专注时长 is the source of truth; the picker only diverges once the user
    // chooses something. This used to be hard-wired to 25, so changing the setting had
    // no effect on this screen at all.
    LaunchedEffect(state.focusMinutes) {
        if (!durationSeeded && state.focusMinutes > 0) {
            selectedMinutes = state.focusMinutes
            durationSeeded = true
        }
    }

    LaunchedEffect(preselectedTodoId) {
        if (preselectedTodoId != null) {
            selectedTodoId = preselectedTodoId
            onConsumePreselection()
        }
    }

    // Offer to tick the linked todo off once a focus round actually finishes.
    LaunchedEffect(timer.completedRounds) {
        if (timer.completedRounds > lastRounds) {
            lastRounds = timer.completedRounds
            feedback.confirm()
            if (timer.todoId != null) {
                val result = snackbarHostState.showSnackbar(
                    message = "已完成一轮专注",
                    actionLabel = "标记待办完成",
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.completeLinkedTodo()
                    feedback.tick()
                }
            } else {
                snackbarHostState.showSnackbar("已完成一轮专注，休息一下")
            }
        }
    }

    val selectedTodo: Todo? = state.todayTodos.firstOrNull { it.id == selectedTodoId }

    // The one flourish in the app, and the only place 400ms is spent: a finished focus round
    // makes the ring breathe once. It runs in its own effect rather than next to the
    // snackbar below, because `showSnackbar` suspends until the snackbar goes away — an
    // animation queued behind it would not start for ten seconds.
    val pulse = remember { Animatable(1f) }
    var celebratedRound by remember { mutableIntStateOf(timer.completedRounds) }
    LaunchedEffect(timer.completedRounds) {
        if (timer.completedRounds > celebratedRound) {
            celebratedRound = timer.completedRounds
            pulse.snapTo(1f)
            pulse.animateTo(
                targetValue = 1.04f,
                animationSpec = motion.tween(MotionDurations.CELEBRATE / 3, MotionEasing.Decelerate)
            )
            pulse.animateTo(
                targetValue = 1f,
                animationSpec = motion.tween(MotionDurations.CELEBRATE * 2 / 3, MotionEasing.Standard)
            )
        }
    }

    val scrollState = rememberScrollState()
    val trackScroll = tabScroll(atTop = { scrollState.value == 0 }) { animate ->
        if (animate) scrollState.animateScrollTo(0) else scrollState.scrollTo(0)
    }
    Scaffold(
        // The chrome is drawn inside the content, not handed to the topBar slot: Material 3
        // paints that slot before its content, so the page would cover the bar. See
        // FrostedTopChrome.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { AppSnackbarHost(snackbarHostState) }
    ) { insets ->
        Box(modifier = Modifier.fillMaxSize().padding(insets)) {
            FrostedTopChrome(
                state = chrome,
                backdrop = backdrop,
                bar = {
                    FloatingTopBar(
                        title = { Text("专注") },
                        actions = { IconButton(onClick = onOpenHistory) { Icon(Icons.Outlined.History, contentDescription = "专注记录") } },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = chrome.barContainerColor()
                        )
                    )
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        // Flat, the scroll area starts below the opaque bar. Frosted, this
                        // is a no-op and the first spacer carries the inset instead, so the
                        // ring slides up under the frost.
                        .padding(top = chrome.containerTopPadding)
                        .then(trackScroll)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(chrome.contentTopPadding + 8.dp))

                    RingProgress(
                        progress = timer.progress,
                        modifier = Modifier
                            .size(248.dp)
                            // The celebration is a scale on the whole ring, text included:
                            // it reads as one breath rather than as a shape changing size.
                            .graphicsLayer {
                                scaleX = pulse.value
                                scaleY = pulse.value
                            },
                        strokeWidth = 14.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = TimeUtils.formatCountdown(timer.remainingSeconds * 1000L),
                                style = MaterialTheme.typography.displaySmall
                            )
                            // 专注 -> 短休息 is a change of what the screen means, so it is
                            // worth a fade rather than a swap. The countdown above it is not:
                            // it changes every second and fading each tick would be a flicker.
                            Crossfade(
                                targetState = timer.phase,
                                animationSpec = motion.tween(MotionDurations.BASE),
                                label = "focusPhase"
                            ) { phase ->
                                Text(
                                    text = when (phase) {
                                        FocusKind.FOCUS -> "专注"
                                        FocusKind.SHORT_BREAK -> "短休息"
                                        FocusKind.LONG_BREAK -> "长休息"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (timer.hasSession) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = timer.todoTitle?.takeIf { it.isNotBlank() } ?: "自由专注",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    if (!timer.hasSession && timer.phase != FocusKind.FOCUS) {
                        // Parked on a break: the focus round ended and this phase is waiting for
                        // a tap. Before the fix there was no way to start it — the only button
                        // on screen hard-coded FocusKind.FOCUS, so the break was unreachable.
                        Text(
                            text = if (timer.phase == FocusKind.LONG_BREAK) "该长休息了" else "该休息一下了",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${timer.totalSeconds / 60} 分钟休息",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.startPendingPhase(context) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("开始休息")
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = { viewModel.start(context, selectedTodo, selectedMinutes, FocusKind.FOCUS) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.SkipNext, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("跳过休息，直接开始专注")
                        }
                    } else if (!timer.hasSession) {
                        // FlowRow, not Row: five chips do not fit on a narrow screen, and a plain
                        // Row squeezed the last one until 自定义 rendered as a vertical strip.
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            durationChoices.forEach { minutes ->
                                FilterChip(
                                    selected = selectedMinutes == minutes,
                                    onClick = { selectedMinutes = minutes },
                                    label = { Text("${minutes}分") }
                                )
                            }
                            FilterChip(
                                selected = selectedMinutes !in durationChoices,
                                onClick = { customDialogOpen = true },
                                label = {
                                    Text(
                                        if (selectedMinutes in durationChoices) "自定义"
                                        else "${selectedMinutes}分"
                                    )
                                }
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = { taskPickerOpen = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = selectedTodo?.title?.takeIf { it.isNotBlank() } ?: "选择任务（可选）",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = {
                                viewModel.start(context, selectedTodo, selectedMinutes, FocusKind.FOCUS)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("开始专注")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { viewModel.toggle(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (timer.isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(if (timer.isRunning) "暂停" else "继续")
                            }
                            OutlinedButton(
                                onClick = { viewModel.skip(context) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.SkipNext, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("跳过")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { confirmAbandon = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.Stop, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("放弃本轮")
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    TodaySummary(
                        minutes = state.focusMinutesToday,
                        rounds = state.roundsToday,
                        goal = state.dailyGoalMinutes
                    )

                    // Clear of the floating navigation bar.
                    Spacer(Modifier.height(48.dp + LocalBottomBarInset.current))
                }
            }
        }
    }

    if (customDialogOpen) {
        var text by remember { mutableStateOf(selectedMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { customDialogOpen = false },
            title = { Text("自定义专注时长") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { raw -> text = raw.filter { it.isDigit() }.take(3) },
                    label = { Text("分钟") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    text.toIntOrNull()?.coerceIn(1, 180)?.let { selectedMinutes = it }
                    customDialogOpen = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { customDialogOpen = false }) { Text("取消") }
            }
        )
    }

    if (taskPickerOpen) {
        AlertDialog(
            onDismissRequest = { taskPickerOpen = false },
            title = { Text("选择任务") },
            text = {
                if (state.todayTodos.isEmpty()) {
                    Text("今天还没有未完成的待办")
                } else {
                    LazyColumn {
                        item {
                            TextButton(
                                onClick = { selectedTodoId = null; taskPickerOpen = false },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("自由专注") }
                        }
                        items(state.todayTodos, key = { it.id }) { todo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedTodoId = todo.id
                                        taskPickerOpen = false
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = todo.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (todo.isDone) {
                                    Icon(Icons.Outlined.Check, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { taskPickerOpen = false }) { Text("关闭") }
            }
        )
    }

    if (confirmAbandon) {
        AlertDialog(
            onDismissRequest = { confirmAbandon = false },
            title = { Text("放弃本轮专注") },
            text = { Text("已进行的时长会照常记入统计。") },
            confirmButton = {
                TextButton(onClick = {
                    confirmAbandon = false
                    viewModel.abandon(context)
                }) { Text("放弃") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAbandon = false }) { Text("继续专注") }
            }
        )
    }
}

@Composable
private fun TodaySummary(minutes: Int, rounds: Int, goal: Int) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeader(title = "今日专注")
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "$minutes 分钟", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "$rounds 轮",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(
                        if (goal <= 0) 0f else (minutes.toFloat() / goal).coerceIn(0f, 1f)
                    )
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "每日目标 $goal 分钟",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}
