package com.timetrace.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The shipped numbers are not arbitrary. 0.8.6 is the "pure blur" set: no scrim at all, the
 * top bar keeping the user's wide 80% ramp, and the tab bar's ramp cut to 10% so its labels
 * sit on one uniform frost instead of on text that goes sharp halfway down the bar. The
 * downsample path stays the default because it is the one that does not flicker on the
 * reporting device (HANDOFF 42).
 */
class BarTuningTest {

    @Test
    fun downsampleBlurIsOnByDefault() {
        assertTrue(BarTuning().downsampleBlur)
        assertTrue(BarTuning.DEFAULTS.downsampleBlur)
    }

    @Test
    fun shippedRampWidthsStayAsTuned() {
        assertEquals(0.80f, BarTuning.DEFAULTS.topRampFromEdge, 0.0001f)
        assertEquals(0.10f, BarTuning.DEFAULTS.bottomRampFromEdge, 0.0001f)
    }

    /** 0 = no colour wash: the bars are the blur and nothing else. */
    @Test
    fun bothBarsHaveNoScrim() {
        assertEquals(0f, BarTuning.DEFAULTS.topTintAlpha, 0.0001f)
        assertEquals(0f, BarTuning.DEFAULTS.bottomTintAlpha, 0.0001f)
        assertEquals(0f, BarTuning().topTintAlpha, 0.0001f)
        assertEquals(0f, BarTuning().bottomTintAlpha, 0.0001f)
    }
}
