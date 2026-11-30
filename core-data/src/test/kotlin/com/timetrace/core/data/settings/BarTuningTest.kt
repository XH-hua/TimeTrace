package com.timetrace.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The shipped numbers are not arbitrary: the top bar's ramp is the user's own 25% from
 * HANDOFF 39.11, and the downsample path is the default since it is the one that does not
 * flicker on the reporting device (HANDOFF 42).
 */
class BarTuningTest {

    @Test
    fun downsampleBlurIsOnByDefault() {
        assertTrue(BarTuning().downsampleBlur)
        assertTrue(BarTuning.DEFAULTS.downsampleBlur)
    }

    @Test
    fun shippedRampWidthsStayAsTuned() {
        assertEquals(0.25f, BarTuning.DEFAULTS.topRampFromEdge, 0.0001f)
        assertEquals(0.40f, BarTuning.DEFAULTS.bottomRampFromEdge, 0.0001f)
    }
}
