package com.timetrace.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.timetrace.core.data.repository.FocusRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.util.TimeUtils
import com.timetrace.core.ui.components.FloatingTopBar
import com.timetrace.core.ui.components.SectionHeader
import com.timetrace.core.ui.components.SettingsCard
import com.timetrace.core.ui.components.SettingsCardDivider
import com.timetrace.core.ui.components.tabScroll
import com.timetrace.core.ui.theme.FrostedTopChrome
import com.timetrace.core.ui.theme.LocalBottomBarInset
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.barContainerColor
import com.timetrace.core.ui.theme.containerTopPadding
import com.timetrace.core.ui.theme.contentTopPadding
import com.timetrace.core.ui.theme.panelColor
import com.timetrace.core.ui.theme.panelShape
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
    ) { insets ->
        Box(modifier = Modifier.fillMaxSize().padding(insets)) {
            FrostedTopChrome(
                state = chrome,
                backdrop = backdrop,
                bar = {
                    FloatingTopBar(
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
                        modifier = Modifier.fillMaxWidth().padding(horizontal = StatsSpacing.inset),
                        horizontalArrangement = Arrangement.spacedBy(StatsSpacing.gap)
                    ) {
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = "${state.doneToday}/${state.totalToday}",
                            icon = Icons.Outlined.CheckCircle,
                            label = "完成待办"
                        )
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = "${state.focusMinutesToday}",
                            icon = Icons.Outlined.Timer,
                            label = "专注分钟"
                        )
                    }
                    Spacer(Modifier.height(StatsSpacing.gap))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = StatsSpacing.inset),
                        horizontalArrangement = Arrangement.spacedBy(StatsSpacing.gap)
                    ) {
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = "${state.roundsToday}",
                            icon = Icons.Outlined.TrackChanges,
                            label = "专注轮数"
                        )
                        StatCard(
                            modifier = Modifier.weight(1f),
                            value = "${state.streakDays}",
                            icon = Icons.Outlined.LocalFireDepartment,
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

                    SectionHeader(title = "近 7 天专注（分钟）")
                    LastSevenDaysChart(days = state.lastSevenDays)

                    SectionHeader(title = "本周汇总")
                    SettingsCard {
                        SummaryRow("本周完成事项", "${state.weekCompletedTodos} 项")
                        SettingsCardDivider()
                        SummaryRow("本周专注总时长", formatStatsDuration(state.weekFocusMinutes))
                        SettingsCardDivider()
                        SummaryRow(
                            "日均专注",
                            formatStatsDuration(state.weekFocusMinutes / 7)
                        )
                    }

                    Spacer(Modifier.height(24.dp))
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
internal fun StatsPanel(
    modifier: Modifier = Modifier,
    tintAlpha: Float = 0.045f,
    content: @Composable () -> Unit
) {
    val accent = LocalThemeAccent.current
    val shape = panelShape()
    val cardColor = accent.copy(alpha = tintAlpha).compositeOver(panelColor(elevated = true))
    Surface(
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.08f), shape),
        shape = shape,
        color = cardColor,
        tonalElevation = 0.dp,
        content = content
    )
}

@Composable
private fun StatCard(modifier: Modifier = Modifier, value: String, icon: ImageVector, label: String) {
    StatsPanel(modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = LocalThemeAccent.current
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .padding(horizontal = StatsSpacing.inset, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun LastSevenDaysChart(days: List<Pair<Long, Int>>) {
    val max = days.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    val accent = LocalThemeAccent.current
    val barShape = RoundedCornerShape(
        topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp
    )
    StatsPanel(Modifier.fillMaxWidth().padding(horizontal = StatsSpacing.inset)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(StatsSpacing.inset).heightIn(min = 140.dp),
            horizontalArrangement = Arrangement.spacedBy(StatsSpacing.gap),
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEach { (date, minutes) ->
                val isToday = TimeUtils.isToday(date)
                val barColor = when {
                    minutes <= 0 -> accent.copy(alpha = 0.14f)
                    isToday -> accent
                    else -> accent.copy(alpha = 0.72f)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = if (minutes > 0) "$minutes" else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((96f * minutes / max).coerceAtLeast(if (minutes > 0) 4f else 2f).dp)
                            .clip(barShape)
                            .background(barColor)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${TimeUtils.toLocalDate(date).dayOfMonth}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                        color = if (isToday) accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
