package com.timetrace.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.components.AppAlertDialog
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.AccentFilterChip as FilterChip
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.SectionHeader
import com.timetrace.core.ui.theme.LocalThemeAccent
import java.time.LocalDate

/**
 * 热力图. Month view is 7 columns by 5-6 rows and fits one screen; year view is one
 * column per week (~53) and scrolls sideways. Both share the same 5 level colour scale.
 */
@Composable
fun HeatmapSection(
    state: HeatmapState,
    onShiftPeriod: (Long) -> Unit,
    onGoToToday: () -> Unit,
    onSelectRange: (HeatmapRange) -> Unit,
    onSelectMetric: (HeatmapMetric) -> Unit,
    onSelectDay: (HeatmapDay) -> Unit
) {
    SectionHeader(title = "热力图")
    StatsPanel(
        modifier = Modifier.fillMaxWidth().padding(horizontal = StatsSpacing.inset),
        tintAlpha = 0.03f
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = StatsSpacing.inset),
                horizontalArrangement = Arrangement.spacedBy(StatsSpacing.gap)
            ) {
                HeatmapMetric.entries.forEach { metric ->
                    FilterChip(
                        selected = state.metric == metric,
                        onClick = { onSelectMetric(metric) },
                        label = { Text(metricLabel(metric)) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = StatsSpacing.inset),
                horizontalArrangement = Arrangement.spacedBy(StatsSpacing.gap)
            ) {
                FilterChip(
                    selected = state.range == HeatmapRange.MONTH,
                    onClick = { onSelectRange(HeatmapRange.MONTH) },
                    label = { Text("月视图") }
                )
                FilterChip(
                    selected = state.range == HeatmapRange.YEAR,
                    onClick = { onSelectRange(HeatmapRange.YEAR) },
                    label = { Text("年视图") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onShiftPeriod(-1) }) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "上一段")
                }
                Text(
                    text = state.title,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onShiftPeriod(1) }) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "下一段")
                }
                if (state.anchor != TimeUtils.today()) {
                    AccentTextButton(onClick = onGoToToday) { Text("今天") }
                }
            }

            when (state.range) {
                HeatmapRange.MONTH -> MonthGrid(state) { onSelectDay(it) }
                HeatmapRange.YEAR -> YearGrid(state) { onSelectDay(it) }
            }

            Spacer(Modifier.height(8.dp))
            HeatmapLegend()
        }
    }
}

@Composable
private fun MonthGrid(state: HeatmapState, onSelectDay: (HeatmapDay) -> Unit) {
    val accent = LocalThemeAccent.current
    val highLevelText = if (accent.luminance() > 0.55f) Color.Black else Color.White
    val cellShape = RoundedCornerShape(6.dp)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = StatsSpacing.inset)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(StatsSpacing.cellGap)) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        state.monthRows.forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StatsSpacing.cellGap)
            ) {
                week.forEach { day ->
                    val isToday = day != null && TimeUtils.isToday(day.date)
                    val todayRing = if (isToday) {
                        Modifier.border(1.5.dp, accent, cellShape).padding(3.dp)
                    } else Modifier
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .then(todayRing)
                            .clip(cellShape)
                            .background(heatColor(day?.level ?: 0))
                            .clickable(enabled = day != null) { day?.let(onSelectDay) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (day != null) {
                            Text(
                                text = TimeUtils.toLocalDate(day.date).dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (day.level >= 3) highLevelText
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                // Keep the last row square when it is short (it never is, but be safe).
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun YearGrid(state: HeatmapState, onSelectDay: (HeatmapDay) -> Unit) {
    // One label per column, showing the month that *starts* in that week. Using the
    // week's Monday would label the previous month, because a month usually begins
    // mid-week.
    val monthLabels: Map<Int, Int> = state.yearColumns.mapIndexedNotNull { index, week ->
        week.firstOrNull { day ->
            day != null && TimeUtils.toLocalDate(day.date).dayOfMonth == 1
        }?.let { first -> index to TimeUtils.toLocalDate(first.date).monthValue }
    }.toMap()

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = StatsSpacing.inset)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            state.yearColumns.forEachIndexed { columnIndex, week ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(end = 3.dp)
                ) {
                    Text(
                        text = monthLabels[columnIndex]?.toString() ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    week.forEach { day ->
                        Box(
                            modifier = Modifier
                                .padding(bottom = 3.dp)
                                .size(12.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(heatColor(day?.level ?: 0))
                                .clickable(enabled = day != null) { day?.let(onSelectDay) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeatmapLegend() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = StatsSpacing.inset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        Text(
            text = "少",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(6.dp))
        (0..4).forEach { level ->
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(heatColor(level))
            )
            Spacer(Modifier.width(3.dp))
        }
        Spacer(Modifier.width(3.dp))
        Text(
            text = "多",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Day detail dialog: tap a cell to see that day's numbers. */
@Composable
fun DayDetailDialog(day: HeatmapDay, onDismiss: () -> Unit) {
    val date: LocalDate = TimeUtils.toLocalDate(day.date)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("%d年%d月%d日 %s".format(date.year, date.monthValue, date.dayOfMonth, TimeUtils.weekdayLabel(date)))
        },
        text = {
            Column {
                val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                DetailRow("完成待办", "%d / %d".format(day.completedTodos, day.totalTodos))
                HorizontalDivider(color = dividerColor)
                DetailRow("专注时长", formatStatsDuration(day.focusMinutes))
                HorizontalDivider(color = dividerColor)
                DetailRow("专注轮数", "%d 轮".format(day.focusRounds))
                HorizontalDivider(color = dividerColor)
                DetailRow("综合得分", day.completedTodos * 10 + day.focusMinutes)
            }
        },
        confirmButton = {
            AccentTextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: Any) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(text = value.toString(), style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"))
    }
}

@Composable
private fun heatColor(level: Int): Color {
    val accent = LocalThemeAccent.current
    return when (level) {
        0 -> accent.copy(alpha = 0.08f)
        1 -> accent.copy(alpha = 0.28f)
        2 -> accent.copy(alpha = 0.50f)
        3 -> accent.copy(alpha = 0.74f)
        else -> accent
    }
}

private fun metricLabel(metric: HeatmapMetric): String = when (metric) {
    HeatmapMetric.FOCUS_MINUTES -> "专注时长"
    HeatmapMetric.COMPLETED_TODOS -> "完成事项"
    HeatmapMetric.SCORE -> "综合得分"
}
