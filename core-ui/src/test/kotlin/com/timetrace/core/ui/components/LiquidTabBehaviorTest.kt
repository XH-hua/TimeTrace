package com.timetrace.core.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidTabBehaviorTest {
    @Test fun collapseAndReverseThresholds() {
        assertFalse(compactAfterScroll(false, false, 63.99f))
        assertTrue(compactAfterScroll(false, false, 64f))
        assertTrue(compactAfterScroll(true, false, 31.99f))
        assertFalse(compactAfterScroll(true, false, 32f))
        assertTrue(compactAfterScroll(true, true, 100f))
    }

    @Test fun consumedScrollIgnoresJitterAndResetsAtTop() {
        val tab = TabChrome().apply { enabled = true }
        repeat(400) { tab.scrollBy(-0.2f) }
        assertFalse(tab.compact)
        tab.scrollBy(-60f)
        tab.scrollBy(3f)
        tab.scrollBy(-6f)
        assertFalse(tab.compact)
        tab.scrollBy(-1f)
        assertTrue(tab.compact)
        tab.scrollBy(30f)
        tab.scrollBy(-2f)
        tab.scrollBy(3f)
        assertTrue(tab.compact)
        tab.scrollBy(1f)
        assertFalse(tab.compact)
        tab.immersive = true
        tab.scrollBy(-64f)
        tab.scrollBy(100f)
        assertTrue(tab.compact)
        tab.reachedTop()
        assertFalse(tab.compact)
    }

    @Test fun landingUsesPhysicalFingerPositionWithRtlAndEdges() {
        assertEquals(0, glassTabAt(-99f, 320f, 4, false))
        assertEquals(3, glassTabAt(400f, 320f, 4, false))
        assertEquals(3, glassTabAt(-99f, 320f, 4, true))
        assertEquals(0, glassTabAt(400f, 320f, 4, true))
        assertEquals(1, glassTabAt(80f, 320f, 4, false))
        assertEquals(2, glassTabAt(80f, 320f, 4, true))
    }

    @Test fun releaseRespectsCancelZoneAndSameTabGesture() {
        assertEquals(1, glassTabDestination(1, 0, true, false, 56f, false))
        assertNull(glassTabDestination(1, 0, true, false, 56.01f, false))
        assertNull(glassTabDestination(1, 0, false, false, 0f, true))
        assertNull(glassTabDestination(0, 0, true, false, 0f, false))
        assertNull(glassTabDestination(0, 0, false, true, 0f, false))
        assertEquals(0, glassTabDestination(0, 0, false, false, 0f, false))
        assertEquals(1f, glassPressAt(24f), 0f)
        assertEquals(0.5f, glassPressAt(40f), 0f)
        assertEquals(0f, glassPressAt(56f), 0f)
    }
}
