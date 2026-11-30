package com.timetrace.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The shipped numbers are not arbitrary: the ramps were widened to 80% / 70% in 0.8.5 so the
 * light→heavy dissolve covers most of each bar instead of being squeezed into a strip (the tab
 * bar read as a flat panel), and the downsample path is the default since it is the one that
 * does not flicker on the reporting device (HANDOFF 42).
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
        assertEquals(0.70f, BarTuning.DEFAULTS.bottomRampFromEdge, 0.0001f)
    }
}
