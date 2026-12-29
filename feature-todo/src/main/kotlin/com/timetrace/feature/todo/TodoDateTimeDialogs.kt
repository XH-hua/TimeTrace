package com.timetrace.feature.todo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.rememberAppHaptics
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.components.AppAlertDialog
import com.timetrace.core.ui.components.AppDialogSurface
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

private fun Color.contrastingText() = if (luminance() > 0.179f) Color.Black else Color.White

// Six Monday-first weeks keep the month controls stationary. Empty cells are spacers.
internal fun todoMonthWeeks(month: YearMonth): List<List<LocalDate?>> {
    val offset = month.atDay(1).dayOfWeek.value - 1
    return List(6) { week ->
        List(7) { column ->
            val day = week * 7 + column - offset + 1
            if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
        }
    }
}

internal fun todoNextMonday(today: LocalDate): LocalDate =
    today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))

@Composable
fun TodoDatePickerDialog(
    initialDate: Long,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = LocalThemeAccent.current
    val feedback = rememberAppHaptics()
    val today = LocalDate.now(TimeUtils.zone)
    var selected by rememberSaveable(initialDate) { mutableStateOf(TimeUtils.toLocalDate(initialDate)) }
    var month by rememberSaveable(initialDate) { mutableStateOf(YearMonth.from(selected)) }

    fun choose(date: LocalDate) {
        feedback.tick()
        selected = date
        month = YearMonth.from(date)
    }

    AppDialogSurface(onDismissRequest = onDismiss) {
        Column(Modifier.padding(20.dp)) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Row(
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), CircleShape)
                        .padding(3.dp)
                ) {
                    listOf(
                        "今天" to today,
                        "明天" to today.plusDays(1),
                        "下周一" to todoNextMonday(today)
                    ).forEach { (label, date) ->
                        val active = selected == date
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            color = if (active) accent else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f).clip(CircleShape)
                                .background(if (active) accent.copy(alpha = 0.16f) else Color.Transparent)
                                .selectable(active) { choose(date) }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { month = month.minusMonths(1) }) {
                        Icon(Icons.Outlined.ChevronLeft, "上个月", tint = accent)
                    }
                    Text(
                        text = "${month.year}年${month.monthValue}月",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        textAlign = TextAlign.Center
                    )
                    IconButton(onClick = { month = month.plusMonths(1) }) {
                        Icon(Icons.Outlined.ChevronRight, "下个月", tint = accent)
                    }
                }
                Row(Modifier.padding(bottom = 8.dp)) {
                    "一二三四五六日".forEach { day ->
                        Text(
                            day.toString(),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                val weeks = remember(month) { todoMonthWeeks(month) }
                weeks.forEach { week ->
                    Row {
                        week.forEach { date ->
                            val cell = Modifier.weight(1f).aspectRatio(1f)
                            if (date != null) {
                                CalendarDay(cell, date, date == selected, date == today) { choose(date) }
                            } else {
                                Spacer(cell)
                            }
                        }
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                AccentTextButton(onClick = onDismiss) { Text("取消") }
                AccentTextButton(onClick = { onSelect(TimeUtils.startOfDay(selected)) }) { Text("确定") }
            }
        }
    }
}

@Composable
private fun CalendarDay(
    modifier: Modifier,
    date: LocalDate,
    selected: Boolean,
    today: Boolean,
    onClick: () -> Unit
) {
    val accent = LocalThemeAccent.current
    val decoration = when {
        selected -> Modifier.background(accent, CircleShape)
        today -> Modifier.border(1.5.dp, accent, CircleShape)
        else -> Modifier
    }
    Box(
        modifier = modifier.padding(2.dp).clip(CircleShape).then(decoration)
            .selectable(selected = selected, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = when {
                selected -> accent.contrastingText()
                today -> accent
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(initialHour, initialMinute, is24Hour = true)
    val accent = LocalThemeAccent.current
    val content = MaterialTheme.colorScheme.onSurface
    val neutralFill = content.copy(alpha = 0.06f)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择提醒时间") },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(
                    state = state,
                    layoutType = TimePickerLayoutType.Vertical,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = neutralFill,
                        clockDialSelectedContentColor = accent.contrastingText(),
                        clockDialUnselectedContentColor = content,
                        selectorColor = accent,
                        containerColor = Color.Transparent,
                        timeSelectorSelectedContainerColor = accent,
                        timeSelectorUnselectedContainerColor = neutralFill,
                        timeSelectorSelectedContentColor = accent.contrastingText(),
                        timeSelectorUnselectedContentColor = content
                    )
                )
            }
        },
        dismissButton = { AccentTextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            AccentTextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text("确定") }
        }
    )
}
