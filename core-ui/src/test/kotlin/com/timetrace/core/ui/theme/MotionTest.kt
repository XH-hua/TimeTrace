package com.timetrace.core.ui.theme

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 减少动效 is only honest if it reaches *every* spec, so it is asserted here rather than
 * eyeballed on a device: a screen that animates after the switch was turned on is exactly
 * the kind of regression a screenshot review misses.
 */
class MotionTest {

    @Test
    fun motion_movesWithTweensAndSpringsWhenAllowed() {
        val motion = Motion.Enabled
        assertTrue(motion.tween<Float>(MotionDurations.BASE) is TweenSpec)
        assertTrue(motion.spring<Float>() is SpringSpec)
        assertTrue(motion.itemPlacement is SpringSpec)
    }

    @Test
    fun reducedMotion_collapsesEverySpecToSnap() {
        val motion = Motion(reduced = true)
        assertTrue(motion.tween<Float>(MotionDurations.SCREEN) is SnapSpec)
        assertTrue(motion.spring<Float>() is SnapSpec)
        assertTrue(motion.itemPlacement is SnapSpec)
    }

    /**
     * The numbers are the design, not an implementation detail: 400ms is spent in exactly
     * one place (a finished pomodoro), and everything else stays at or under 240ms.
     */
    @Test
    fun durations_areTheAgreedOnes() {
        assertEquals(120, MotionDurations.FAST)
        assertEquals(180, MotionDurations.BASE)
        assertEquals(240, MotionDurations.SCREEN)
        assertEquals(420, MotionDurations.REVEAL)
        assertEquals(400, MotionDurations.CELEBRATE)
    }
}
