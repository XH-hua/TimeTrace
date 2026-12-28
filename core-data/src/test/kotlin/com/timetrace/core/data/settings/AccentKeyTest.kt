package com.timetrace.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AccentKeyTest {
    private val settings = AppSettings(
        visualStyle = VisualStyle.LIQUID_GLASS,
        brandPalette = "LAVENDER",
        dynamicColor = true,
        themeAccents = mapOf("LAVENDER" to "ROSE", "WALLPAPER" to "CYAN")
    )

    @Test fun wallpaperIsIndependentOfHiddenPalette() {
        assertEquals("WALLPAPER", settings.accentKey(true))
        assertEquals("WALLPAPER", settings.copy(brandPalette = "TEAL").accentKey(true))
        val restored = settings.copy(dynamicColor = false)
        assertEquals("ROSE", restored.themeAccents[restored.accentKey(true)])
    }

    @Test fun unsupportedAndroidRetainsPresetDespiteSavedSwitch() {
        assertEquals("LAVENDER", settings.accentKey(false))
    }

    @Test fun minimalDoesNotActivateWallpaperOverride() {
        assertEquals("LAVENDER", settings.copy(visualStyle = VisualStyle.MINIMAL).accentKey(true))
    }
}
