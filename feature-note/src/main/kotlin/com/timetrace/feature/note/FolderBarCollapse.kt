package com.timetrace.feature.note

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.timetrace.core.data.settings.FloatingBarMode
import kotlin.math.abs

internal class FolderBarCollapse(private val enabled: Boolean, private val mode: FloatingBarMode) {
    var compact by mutableStateOf(false)
        private set
    private var distance = 0f

    // Match TabChrome: negative consumed Y browses forward, reverse motion cancels progress.
    fun scrollBy(consumedDp: Float) {
        if (!enabled || abs(consumedDp) < 0.25f) return
        if (compact && mode == FloatingBarMode.IMMERSIVE) return
        val directed = if (compact) consumedDp else -consumedDp
        distance = (distance + directed).coerceAtLeast(0f)
        val threshold = if (compact) 32f else 64f
        if (distance >= threshold) {
            compact = !compact
            distance = 0f
        }
    }

    fun expand() {
        compact = false
        distance = 0f
    }
}
