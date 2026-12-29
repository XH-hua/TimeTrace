package com.timetrace.feature.todo

import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.FloatingScaffold
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.timetrace.core.ui.components.AccentFilterChip as FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.timetrace.core.ui.components.AccentSwitch as Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.model.Priority
import com.timetrace.core.data.model.RepeatRule
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.ConfirmDialog
import com.timetrace.core.ui.components.SectionHeader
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
    val context = LocalContext.current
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("要做什么") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::onNoteChange,
                label = { Text("备注") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            SectionHeader(title = "日期")
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = TimeUtils.describeDay(state.date),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    val local = TimeUtils.toLocalDate(state.date)
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            viewModel.onDateChange(
                                TimeUtils.startOfDay(java.time.LocalDate.of(year, month + 1, day))
                            )
                        },
                        local.year,
                        local.monthValue - 1,
                        local.dayOfMonth
                    ).show()
                }) { Text("选择日期") }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.date == TimeUtils.today(),
                    onClick = { viewModel.onDateChange(TimeUtils.today()) },
                    label = { Text("今天") }
                )
                FilterChip(
                    selected = state.date == TimeUtils.shiftDays(TimeUtils.today(), 1),
                    onClick = { viewModel.onDateChange(TimeUtils.shiftDays(TimeUtils.today(), 1)) },
                    label = { Text("明天") }
                )
                FilterChip(
                    selected = state.date == TimeUtils.shiftDays(TimeUtils.today(), -1),
                    onClick = { viewModel.onDateChange(TimeUtils.shiftDays(TimeUtils.today(), -1)) },
                    label = { Text("昨天") }
                )
            }

            SectionHeader(title = "优先级")
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Priority.entries.forEach { priority ->
                    FilterChip(
                        selected = state.priority == priority,
                        onClick = { viewModel.onPriorityChange(priority) },
                        label = {
                            Text(
                                when (priority) {
                                    Priority.NORMAL -> "普通"
                                    Priority.IMPORTANT -> "重要"
                                    Priority.URGENT -> "紧急"
                                }
                            )
                        }
                    )
                }
            }

            SectionHeader(title = "重复")
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RepeatRule.entries.forEach { rule ->
                    FilterChip(
                        selected = state.repeat == rule,
                        onClick = { viewModel.onRepeatChange(rule) },
                        label = {
                            Text(
                                when (rule) {
                                    RepeatRule.NONE -> "不重复"
                                    RepeatRule.DAILY -> "每天"
                                    RepeatRule.WEEKLY -> "每周"
                                    RepeatRule.MONTHLY -> "每月"
                                }
                            )
                        }
                    )
                }
            }

            SectionHeader(title = "提醒")
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "到点提醒我", modifier = Modifier.weight(1f))
                Switch(
                    checked = state.reminderEnabled,
                    onCheckedChange = viewModel::onReminderToggle
                )
            }
            if (state.reminderEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.reminderAt?.let { TimeUtils.formatDateTime(it) } ?: "未设置",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        val current = state.reminderAt ?: System.currentTimeMillis()
                        val local = TimeUtils.toLocalDateTime(current)
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                val date = TimeUtils.toLocalDate(state.date)
                                val combined = date.atTime(hour, minute)
                                    .atZone(TimeUtils.zone)
                                    .toInstant()
                                    .toEpochMilli()
                                viewModel.onReminderTimeChange(combined)
                            },
                            local.hour,
                            local.minute,
                            true
                        ).show()
                    }) { Text("修改时间") }
                }
            }
            Spacer(Modifier.height(48.dp))
        }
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
