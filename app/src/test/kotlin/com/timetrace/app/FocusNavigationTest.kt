package com.timetrace.app

import com.timetrace.core.data.model.FocusKind
import com.timetrace.feature.focus.FocusTimerState
import com.timetrace.feature.focus.prefersCompactNavigation
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusNavigationTest {
    private val idle = FocusTimerState()

    @Test fun manualFlowKeepsPausedFocusAndWaitingForBreakCompact() {
        assertFalse(idle.prefersCompactNavigation)
        assertTrue(idle.copy(isRunning = true, hasSession = true).prefersCompactNavigation)
        assertTrue(idle.copy(hasSession = true).prefersCompactNavigation)
        FocusKind.entries.filter { it != FocusKind.FOCUS }.forEach { phase ->
            assertTrue(idle.copy(phase = phase).prefersCompactNavigation)
        }
        assertFalse(idle.copy(completedRounds = 1).prefersCompactNavigation)
    }

    @Test fun autoBreakExpandsForManualNextRoundAndAutoAllKeepsNextRoundCompact() {
        FocusKind.entries.filter { it != FocusKind.FOCUS }.forEach { phase ->
            assertTrue(idle.copy(phase = phase, hasSession = true, isRunning = true).prefersCompactNavigation)
        }
        val nextRound = idle.copy(completedRounds = 1)
        assertFalse(nextRound.prefersCompactNavigation)
        assertTrue(nextRound.copy(hasSession = true, isRunning = true).prefersCompactNavigation)
    }
}
