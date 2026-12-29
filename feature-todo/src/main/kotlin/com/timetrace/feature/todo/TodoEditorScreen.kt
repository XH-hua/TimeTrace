package com.timetrace.feature.todo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Priority
import com.timetrace.core.data.model.RepeatRule
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AccentFilterChip
import com.timetrace.core.ui.components.AccentSwitch
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.FloatingScaffold
import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.SettingsCard
import com.timetrace.core.ui.components.SettingsCardDivider
import com.timetrace.core.ui.components.SettingsChoiceHeader
import com.timetrace.core.ui.components.SettingsRow
import com.timetrace.core.ui.components.accentTextFieldColors
import com.timetrace.core.ui.components.appTopBarColors
import com.timetrace.core.ui.util.rememberViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoEditorScreen(
    todoRepository: TodoRepository,
    todoId: String?,
    initialDate: Long,
    onBack: () -> Unit
) {
    val viewModel = rememberViewModel(key = todoId ?: "new-todo") {
        TodoEditorViewModel(todoRepository, todoId, initialDate)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showDate by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    FloatingScaffold(
        topBar = {
            FloatingTopBar(
                title = { Text(if (state.isNew) "新建待办" else "编辑待办") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.save { onBack() } }) {
                        Icon(Icons.Outlined.Check, contentDescription = "保存")
                    }
                    if (!state.isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "删除")
                        }
                    }
                },
                colors = appTopBarColors()
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(vertical = 8.dp)
        ) {
            SettingsCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.title,
                        onValueChange = viewModel::onTitleChange,
                        label = { Text("要做什么") },
                        singleLine = true,
                        colors = accentTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.note,
                        onValueChange = viewModel::onNoteChange,
                        label = { Text("备注") },
                        minLines = 2,
                        colors = accentTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val chips = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 8.dp)
            SettingsCard {
                SettingsRow(title = TimeUtils.formatDate(state.date)) {
                    AccentTextButton(onClick = { showDate = true }) { Text("选择日期") }
                }
                SettingsCardDivider()
                FlowRow(chips.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val today = TimeUtils.today()
                    listOf("今天" to 0L, "明天" to 1L, "昨天" to -1L).forEach { (label, offset) ->
                        val date = TimeUtils.shiftDays(today, offset)
                        AccentFilterChip(
                            selected = state.date == date,
                            onClick = { viewModel.onDateChange(date) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            SettingsCard {
                SettingsChoiceHeader("优先级")
                FlowRow(chips, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { priority ->
                        val label = when (priority) {
                            Priority.NORMAL -> "普通"
                            Priority.IMPORTANT -> "重要"
                            Priority.URGENT -> "紧急"
                        }
                        AccentFilterChip(
                            selected = state.priority == priority,
                            onClick = { viewModel.onPriorityChange(priority) },
                            label = { Text(label) }
                        )
                    }
                }
                SettingsCardDivider()
                SettingsChoiceHeader("重复")
                FlowRow(chips, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RepeatRule.entries.forEach { rule ->
                        val label = when (rule) {
                            RepeatRule.NONE -> "不重复"
                            RepeatRule.DAILY -> "每天"
                            RepeatRule.WEEKLY -> "每周"
                            RepeatRule.MONTHLY -> "每月"
                        }
                        AccentFilterChip(
                            selected = state.repeat == rule,
                            onClick = { viewModel.onRepeatChange(rule) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            SettingsCard {
                SettingsRow(title = "到点提醒我") {
                    AccentSwitch(
                        checked = state.reminderEnabled,
                        onCheckedChange = viewModel::onReminderToggle
                    )
                }
                if (state.reminderEnabled) {
                    SettingsCardDivider()
                    SettingsRow(title = state.reminderAt?.let(TimeUtils::formatDateTime) ?: "未设置") {
                        AccentTextButton(onClick = { showTime = true }) { Text("修改时间") }
                    }
                }
            }
            Spacer(Modifier.height(48.dp))
        }
    }

    if (showDate) {
        TodoDatePickerDialog(
            initialDate = state.date,
            onSelect = {
                viewModel.onDateChange(it)
                showDate = false
            },
            onDismiss = { showDate = false }
        )
    }
    if (showTime) {
        val local = TimeUtils.toLocalDateTime(state.reminderAt ?: System.currentTimeMillis())
        TodoTimePickerDialog(
            initialHour = local.hour,
            initialMinute = local.minute,
            onConfirm = { hour, minute ->
                val reminder = TimeUtils.toLocalDate(state.date).atTime(hour, minute)
                    .atZone(TimeUtils.zone).toInstant().toEpochMilli()
                viewModel.onReminderTimeChange(reminder)
                showTime = false
            },
            onDismiss = { showTime = false }
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "删除待办",
            message = "这条待办会被移到回收站。",
            confirmLabel = "删除",
            onConfirm = { confirmDelete = false; viewModel.delete { onBack() } },
            onDismiss = { confirmDelete = false }
        )
    }
}
