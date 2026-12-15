package com.timetrace.feature.note

import org.junit.Assert.assertEquals
import org.junit.Test

class PrivacyPullTest {

    @Test
    fun bottomReboundNeverCrossesZeroIntoTheSyncDrawer() {
        assertEquals(0f, clampSettleValue(start = -120f, target = 0f, animated = 18f))
        assertEquals(-24f, clampSettleValue(start = -120f, target = 0f, animated = -24f))
    }
}
