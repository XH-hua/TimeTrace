package com.timetrace.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The shipped numbers are not arbitrary. [BarTuning.DEFAULTS] is the shipping look: no scrim,
 * wide gradient bands (80% / 70%), heavy ends 15 / 45 dp. [BarTuning.EXPERIMENTAL] is the
 * 调试选项 · 实验模式 alternative: one short 10% ramp, the same numbers on both bars, a lighter
 * 25 dp heavy end. The downsample path stays the default because it is the one that does not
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
        assertEquals(0.80f, BarTuning.DEFAULTS.topRampFromEdge, 0.0001f)
        assertEquals(0.70f, BarTuning.DEFAULTS.bottomRampFromEdge, 0.0001f)
        assertEquals(15f, BarTuning.DEFAULTS.topHeavyBlur, 0.0001f)
        assertEquals(45f, BarTuning.DEFAULTS.bottomHeavyBlur, 0.0001f)
    }

    /** 0 = no colour wash anywhere: both bars and the FAB are the blur and nothing else. */
    @Test
    fun nothingHasAScrim() {
        assertEquals(0f, BarTuning.DEFAULTS.topTintAlpha, 0.0001f)
        assertEquals(0f, BarTuning.DEFAULTS.bottomTintAlpha, 0.0001f)
        assertEquals(0f, BarTuning.DEFAULTS.fabTintAlpha, 0.0001f)
        assertEquals(0f, BarTuning.EXPERIMENTAL.topTintAlpha, 0.0001f)
        assertEquals(0f, BarTuning.EXPERIMENTAL.bottomTintAlpha, 0.0001f)
        assertEquals(0f, BarTuning.EXPERIMENTAL.fabTintAlpha, 0.0001f)
    }

    /** 实验模式: one short ramp, both bars identical, heavy end pulled in to 25 dp. */
    @Test
    fun experimentalModeIsTheFlatPaneSet() {
        assertEquals(0.10f, BarTuning.EXPERIMENTAL.topRampFromEdge, 0.0001f)
        assertEquals(0.10f, BarTuning.EXPERIMENTAL.bottomRampFromEdge, 0.0001f)
        assertEquals(25f, BarTuning.EXPERIMENTAL.topHeavyBlur, 0.0001f)
        assertEquals(25f, BarTuning.EXPERIMENTAL.bottomHeavyBlur, 0.0001f)
        assertEquals(BarTuning.EXPERIMENTAL.topBlur, BarTuning.EXPERIMENTAL.bottomBlur, 0.0001f)
    }
}
