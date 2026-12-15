package com.timetrace.app

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.timetrace.core.ui.theme.TimeTraceTheme
import com.timetrace.core.ui.theme.VisualCapabilities
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.theme.effectiveFor
import com.timetrace.core.ui.theme.isDegradedOn
import com.timetrace.core.ui.theme.isHeavy
import com.timetrace.core.ui.theme.specFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Guards the two things that are easy to break when a visual tier is added: the shape of
 * the composition, and the tier table itself.
 */
@RunWith(AndroidJUnit4::class)
class ThemeStyleTest {

    @get:Rule
    val compose = createComposeRule()

    /**
     * 0.3.2 regression. TimeTraceTheme used to wrap content in a Box for the glass tier
     * only, so switching tiers moved content to a different position in the tree and
     * discarded every remember inside it — including rememberNavController(), which is
     * why changing 视觉风格 threw the user back to the memo list.
     */
    @Test
    fun switchingTierKeepsStateRememberedInsideTheTheme() {
        var style by mutableStateOf(VisualStyle.MATERIAL3)
        var taps = -1
        compose.setContent {
            TimeTraceTheme(dynamicColor = false, visualStyle = style) {
                var count by remember { mutableIntStateOf(0) }
                taps = count
                Text("taps=" + count, modifier = Modifier.clickable { count++ })
            }
        }

        compose.onNodeWithText("taps=0").performClick()
        compose.onNodeWithText("taps=1").assertExists()

        style = VisualStyle.MINIMAL
        compose.waitForIdle()
        compose.onNodeWithText("taps=1").assertExists()

        style = VisualStyle.GLASS
        compose.waitForIdle()
        compose.onNodeWithText("taps=1").assertExists()

        assertEquals(1, taps)
    }

    /** A tier is data, so what a tier promises can be checked without a screenshot. */
    @Test
    fun eachTierCarriesItsOwnDecorationRules() {
        val material = specFor(VisualStyle.MATERIAL3)
        val minimal = specFor(VisualStyle.MINIMAL)
        val glass = specFor(VisualStyle.GLASS)

        // 简约 separates cards with a hairline and refuses wallpaper tinting.
        assertTrue(minimal.panelBorderAlpha > 0f)
        assertTrue(material.panelBorderAlpha == 0f)
        assertTrue(!minimal.honoursDynamicColor)
        assertTrue(material.honoursDynamicColor)

        // Glass is the only tier that lowers a surface alpha — that is what lets the
        // backdrop read through the panels and what the whole tier is for.
        val base = material.light
        val frosted = glass.transform(base)
        assertTrue(frosted.surface.alpha < base.surface.alpha)
        assertTrue(material.transform(base).surface.alpha == base.surface.alpha)

        // Cards must not look identical across tiers.
        assertTrue(minimal.cornerScale < material.cornerScale)

        // Every tier has a palette of its own, in both modes.
        assertTrue(minimal.light.surface != material.light.surface)
        assertTrue(glass.dark.surface == material.dark.surface)
    }

    /** Only the two glass tiers pay for a blur, and only they carry a glass lip. */
    @Test
    fun onlyTheGlassTiersBlur() {
        val liquid = specFor(VisualStyle.LIQUID_GLASS)

        assertTrue(specFor(VisualStyle.GLASS).chromeBlur != null)
        assertTrue(liquid.chromeBlur != null)
        assertTrue(specFor(VisualStyle.MINIMAL).chromeBlur == null)
        assertTrue(specFor(VisualStyle.MATERIAL3).chromeBlur == null)

        // Liquid glass keeps a non-null radius only as the shared heavy/recording gate. Its
        // actual blur, lens, scrim and rim belong to AndroidLiquidGlass, so the legacy
        // tint/hairline/highlight knobs must stay off instead of fighting the library.
        assertTrue(liquid.chromeBlur != null)
        assertTrue(liquid.chromeTintAlpha == 0f)
        assertTrue(liquid.chromeHairlineAlpha == 0f)
        assertTrue(liquid.chromeHighlightAlpha == 0f)
    }

    /**
     * A device without RenderEffect must not be handed a blur it cannot run, and 液态玻璃
     * must step down to 毛玻璃 rather than pretend.
     */
    @Test
    fun aDeviceWithoutBlurSupportLosesTheBlurAndTheLiquidTier() {
        val crippled = VisualCapabilities(realBlur = false, liquidGlass = false)
        val capable = VisualCapabilities(realBlur = true, liquidGlass = true)

        assertEquals(VisualStyle.GLASS, VisualStyle.LIQUID_GLASS.effectiveFor(crippled))
        assertEquals(VisualStyle.LIQUID_GLASS, VisualStyle.LIQUID_GLASS.effectiveFor(capable))
        assertEquals(VisualStyle.GLASS, VisualStyle.GLASS.effectiveFor(crippled))
        assertEquals(VisualStyle.MINIMAL, VisualStyle.MINIMAL.effectiveFor(crippled))

        assertTrue(VisualStyle.LIQUID_GLASS.isDegradedOn(crippled))
        assertTrue(VisualStyle.GLASS.isDegradedOn(crippled))
        assertTrue(!VisualStyle.MINIMAL.isDegradedOn(crippled))
        assertTrue(VisualStyle.GLASS.isHeavy)
        assertTrue(VisualStyle.LIQUID_GLASS.isHeavy)
        assertTrue(!VisualStyle.MATERIAL3.isHeavy)
    }
}
