package com.timetrace.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import com.timetrace.core.ui.components.tabScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.repository.FocusRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.SectionHeader
import com.timetrace.core.ui.theme.FrostedTopChrome
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.barContainerColor
import com.timetrace.core.ui.theme.containerTopPadding
import com.timetrace.core.ui.theme.contentTopPadding
import com.timetrace.core.ui.theme.rememberBackdropState
import com.timetrace.core.ui.theme.rememberTopChrome
import com.timetrace.core.ui.util.rememberViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    todoRepository: TodoRepository,
    focusRepository: FocusRepository,
    settingsRepository: SettingsRepository
) {
    val viewModel = rememberViewModel {
        StatsViewModel(todoRepository, focusRepository, settingsRepository)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val heatmap by viewModel.heatmap.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()

    // The chrome floats over the page, so it needs a recording that excludes itself.
    val backdrop = rememberBackdropState()
    // Status bar + the 64dp app bar, which is all the chrome this page has.
    val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val chrome = rememberTopChrome(seedHeight = statusBarInset + 64.dp)

    val scrollState = rememberScrollState()
    val trackScroll = tabScroll(atTop = { scrollState.value == 0 }) { animate ->
        if (animate) scrollState.animateScrollTo(0) else scrollState.scrollTo(0)
    }
    Scaffold(
        // The chrome is drawn inside the content, not handed to the topBar slot: Material 3
        // paints that slot before its content, so the page would cover the bar. See
        // FrostedTopChrome.
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            FrostedTopChrome(
                state = chrome,
                backdrop = backdrop,
                bar = {
                    TopAppBar(
                        title = { Text("统计") },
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
                        // cards slide up under the frost.
                        .padding(top = chrome.containerTopPadding)
                        .then(trackScroll)
                        .verticalScroll(scrollState)
                ) {
                    Spacer(Modifier.height(chrome.contentTopPadding))

                    SectionHeader(title = "今日概览")
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = "${state.doneToday}/${state.totalToday}",
                            label = "完成待办"
                        )
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = "${state.focusMinutesToday}",
                            label = "专注分钟"
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = "${state.roundsToday}",
                            label = "专注轮数"
                        )
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = "${state.streakDays}",
                            label = "连续打卡（天）"
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    HeatmapSection(
                        state = heatmap,
                        onShiftPeriod = viewModel::shiftPeriod,
                        onGoToToday = viewModel::goToToday,
                        onSelectRange = viewModel::setRange,
                        onSelectMetric = viewModel::setMetric,
                        onSelectDay = viewModel::selectDay
                    )

                    SectionHeader(title = "近 7 天专注")
                    LastSevenDaysChart(days = state.lastSevenDays)

                    SectionHeader(title = "本周汇总")
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        SummaryRow("本周完成事项", "${state.weekCompletedTodos} 项")
                        SummaryRow("本周专注总时长", "${state.weekFocusMinutes} 分钟")
                        SummaryRow(
                            "日均专注",
                            "${if (state.weekFocusMinutes == 0) 0 else state.weekFocusMinutes / 7} 分钟"
                        )
                    }

                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = "月度报告与成就系统将在后续版本提供",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    // Clear of the floating navigation bar.
                    Spacer(Modifier.height(48.dp + LocalBottomBarInset.current))
                }
            }
        }
    }

    selectedDay?.let { day ->
        DayDetailDialog(day = day, onDismiss = { viewModel.selectDay(null) })
    }
}

@Composable
private fun StatCard(modifier: Modifier = Modifier, value: String, label: String) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun LastSevenDaysChart(days: List<Pair<Long, Int>>) {
    val max = days.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    Row(
        modifier = Modifier.fillMaxWidth().height(140.dp).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEach { (date, minutes) ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = if (minutes > 0) "$minutes" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((96f * minutes / max).coerceAtLeast(if (minutes > 0) 4f else 2f).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (minutes > 0) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${TimeUtils.toLocalDate(date).dayOfMonth}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
