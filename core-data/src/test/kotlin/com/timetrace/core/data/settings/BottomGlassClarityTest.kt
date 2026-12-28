package com.timetrace.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class BottomGlassClarityTest {
    @Test fun restoresEveryPresetAndDefaultsForAbsentOrUnknownValues() {
        BottomGlassClarity.entries.forEach { assertEquals(it, BottomGlassClarity.fromPreference(it.name)) }
        assertEquals(BottomGlassClarity.BALANCED, BottomGlassClarity.fromPreference(null))
        assertEquals(BottomGlassClarity.BALANCED, BottomGlassClarity.fromPreference("future-profile"))
        assertEquals(BottomGlassClarity.BALANCED, AppSettings().bottomGlassClarity)
    }
}
