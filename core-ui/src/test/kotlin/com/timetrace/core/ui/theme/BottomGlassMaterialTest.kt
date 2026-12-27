package com.timetrace.core.ui.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomGlassMaterialTest {
    @Test fun balancedMatchesPolishAtRestAndAtFullPress() {
        val balance = BottomGlassMaterial.Balanced
        assertEquals(7.dp, balance.capsule.blur)
        assertEquals(4.dp, balance.selection.blur)
        assertEquals(3.5.dp, balance.fab.blur)
        val channels = listOf(balance.capsule, balance.selection, balance.fab)
        listOf(.32f, .18f, .28f).zip(channels).forEach { (expected, channel) ->
            assertEquals(expected, channel.alpha(0f), .0001f)
        }
        listOf(.22f, .06f, .18f).zip(channels).forEach { (expected, channel) ->
            assertEquals(expected, channel.alpha(1f), .0001f)
        }
    }

    @Test fun allOpticsStayBlurredAndOrderedThroughoutThePress() {
        val presets = listOf(BottomGlassMaterial.Clear, BottomGlassMaterial.Balanced, BottomGlassMaterial.Soft)
        val channels = listOf(presets.map { it.capsule }, presets.map { it.selection }, presets.map { it.fab })
        channels.forEach { channel ->
            assertTrue(channel.all { it.blur > 0.dp })
            assertTrue(channel.zipWithNext().all { (a, b) -> a.blur < b.blur })
            for (step in 0..10) {
                assertTrue(channel.zipWithNext().all { (a, b) -> a.alpha(step / 10f) < b.alpha(step / 10f) })
            }
        }
    }
}
