package com.timetrace.core.ui.theme

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassExperimentsTest {
    @Test fun edgeColorOffsetsAreLimitedPerSurface() {
        assertEquals(.384f, glassChannelOffset(KyantGlassRole.CHROME), .0001f)
        assertEquals(1.2768f, glassChannelOffset(KyantGlassRole.SELECTED_TAB), .0001f)
        assertEquals(.9f, glassChannelOffset(KyantGlassRole.FLOATING_BUTTON), .0001f)
        assertEquals(0f, glassChannelOffset(KyantGlassRole.TOP_CHROME), 0f)
    }

    @Test fun zoomStaysInRequestedRangeAndMasksAreIndependent() {
        assertEquals(1.03f, centerMagnification(-1f), .0001f)
        assertEquals(1.08f, centerMagnification(2f), .0001f)
        assertTrue(GlassExperiments(2).let { !it.dispersion && it.magnification && !it.connection })
    }

    @Test fun connectionRequiresAnInwardDragWithinFourDpAndMirrors() {
        val bar = Rect(0f, 0f, 280f, 52f)
        assertNull(glassJoin(bar, Rect(288f, 0f, 340f, 52f), 4f, -2f))
        assertNull(glassJoin(bar, Rect(284.5f, -3.5f, 343.5f, 55.5f), 4f, 0f))
        assertNull(glassJoin(bar, Rect(284.5f, -3.5f, 343.5f, 55.5f), 4f, -2f))
        assertNull(glassJoin(bar, Rect(283f, -80f, 335f, -28f), 4f, -2f))
        val near = Rect(282f, 0f, 334f, 52f)
        assertNull(glassJoin(bar, near, 4f, 0f))
        assertNull(glassJoin(bar, near, 4f, 2f))
        val close = glassJoin(bar, near, 4f, -2f)
        val mirrored = glassJoin(bar, Rect(-54f, 0f, -2f, 52f), 4f, 2f)
        assertNotNull(close)
        assertNotNull(mirrored)
        assertEquals(close!!.width, mirrored!!.width, .001f)
        assertTrue(close.start.x < close.end.x && mirrored.start.x > mirrored.end.x)
    }

    @Test fun waistEasesOutAsGlassBodiesSeparate() {
        val bar = Rect(0f, 0f, 280f, 52f)
        val touching = glassJoin(bar, Rect(280f, 0f, 332f, 52f), 4f, -4f)!!
        val separating = glassJoin(bar, Rect(283f, 0f, 335f, 52f), 4f, -2f)!!
        assertTrue(separating.width < touching.width * 0.25f)
        assertNull(glassJoin(bar, Rect(284f, 0f, 336f, 52f), 4f, -1f))
    }
}
