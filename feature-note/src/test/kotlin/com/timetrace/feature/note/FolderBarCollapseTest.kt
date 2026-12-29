package com.timetrace.feature.note

import com.timetrace.core.data.settings.FloatingBarMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderBarCollapseTest {
    @Test fun disabledStaysExpandedInBothModes() {
        for (mode in FloatingBarMode.entries) {
            val bar = FolderBarCollapse(false, mode)
            bar.scrollBy(-200f)
            assertFalse(bar.compact)
        }
    }

    @Test fun smartCollapsesAt64AndExpandsAt32() {
        val bar = FolderBarCollapse(true, FloatingBarMode.SMART)
        bar.scrollBy(-63f)
        assertFalse(bar.compact)
        bar.scrollBy(-1f)
        assertTrue(bar.compact)
        bar.scrollBy(31f)
        assertTrue(bar.compact)
        bar.scrollBy(1f)
        assertFalse(bar.compact)
    }

    @Test fun immersiveIgnoresReverseScrollUntilTop() {
        val bar = FolderBarCollapse(true, FloatingBarMode.IMMERSIVE)
        bar.scrollBy(-64f)
        assertTrue(bar.compact)
        bar.scrollBy(150f)
        assertTrue(bar.compact)
        bar.expand() // reached top
        assertFalse(bar.compact)
    }

    @Test fun tappingCapsuleRequiresAnotherFull64InBothModes() {
        for (mode in FloatingBarMode.entries) {
            val bar = FolderBarCollapse(true, mode)
            bar.scrollBy(-90f)
            bar.scrollBy(20f)
            assertTrue(bar.compact)
            bar.expand()
            assertFalse(bar.compact)
            bar.scrollBy(-63f)
            assertFalse(bar.compact)
            bar.scrollBy(-1f)
            assertTrue(bar.compact)
        }
    }

    @Test fun reverseDistanceOffsetsProgressAndTinyDeltasAreIgnored() {
        val bar = FolderBarCollapse(true, FloatingBarMode.SMART)
        bar.scrollBy(-60f)
        bar.scrollBy(10f)
        bar.scrollBy(-13f)
        repeat(10) { bar.scrollBy(-0.2f) }
        assertFalse(bar.compact)
        bar.scrollBy(-1f)
        assertTrue(bar.compact)
    }
}
