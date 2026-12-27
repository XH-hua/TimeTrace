package com.timetrace.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class FloatingBarModeTest {
    @Test fun preferenceRestoresBothModesAndDefaultsForOlderOrInvalidData() {
        FloatingBarMode.entries.forEach { assertEquals(it, FloatingBarMode.fromPreference(it.name)) }
        assertEquals(FloatingBarMode.SMART, FloatingBarMode.fromPreference(null))
        assertEquals(FloatingBarMode.SMART, FloatingBarMode.fromPreference("ALWAYS_COMPACT"))
        assertEquals(FloatingBarMode.SMART, AppSettings().floatingBarMode)
    }
}
