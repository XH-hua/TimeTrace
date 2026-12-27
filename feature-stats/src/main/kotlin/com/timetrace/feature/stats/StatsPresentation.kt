package com.timetrace.feature.stats

import androidx.compose.ui.unit.dp

internal object StatsSpacing {
    val inset = 16.dp
    val gap = 8.dp
    val cellGap = 4.dp
}

internal fun formatStatsDuration(minutes: Int): String {
    val safeMinutes = minutes.coerceAtLeast(0)
    val hours = safeMinutes / 60
    val remainder = safeMinutes % 60
    return when {
        hours == 0 -> "${remainder} 分钟"
        remainder == 0 -> "${hours} 小时"
        else -> "${hours} 小时 ${remainder} 分钟"
    }
}
