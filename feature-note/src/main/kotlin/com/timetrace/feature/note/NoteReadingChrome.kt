package com.timetrace.feature.note

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class NoteReadingChrome(private val hideDistance: Float, private val revealDistance: Float) {
    var hidden by mutableStateOf(false)
        private set

    private var travel = 0f

    fun onScroll(delta: Float, position: Int, range: Int) {
        if (position == 0 || range <= hideDistance) {
            reveal()
            return
        }
        if (delta == 0f) return
        if (hidden) {
            travel = if (delta < 0f) travel - delta else 0f
            if (travel >= revealDistance) reveal()
        } else {
            travel = if (delta > 0f) travel + delta else 0f
            if (travel >= hideDistance) {
                hidden = true
                travel = 0f
            }
        }
    }

    fun reveal() {
        hidden = false
        travel = 0f
    }
}
