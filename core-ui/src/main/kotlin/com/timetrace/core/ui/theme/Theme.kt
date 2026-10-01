package com.timetrace.core.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The tier in force, so components can ask for a panel colour, a corner or a hairline
 * without knowing which tier they are in. The enum itself is in Styles.kt.
 */
val LocalVisualSpec = staticCompositionLocalOf { specFor(VisualStyle.MINIMAL) }

/**
 * The colour scheme before the tier's transform. The glass tier lowers the alpha of some
 * roles so the backdrop shows through, but a bottom-bar fade or a scrim still has to be
 * able to actually hide the content sliding under it, so those read this instead.
 */
val LocalBaseColorScheme = staticCompositionLocalOf<ColorScheme?> { null }

/**
 * How much room scrolling tab content must leave at the bottom so its last row stays
 * reachable. The navigation bar floats over the content — that is what lets items slide
 * under the fade — so each list reserves the space itself instead of the shell cutting
 * the content short with padding.
 */
val LocalBottomBarInset = compositionLocalOf { 0.dp }

/**
 * Applies a tier: pick a palette (or the wallpaper's), transform it, paint the backdrop
 * and publish the spec that the shared components read.
 */
@Composable
fun TimeTraceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    visualStyle: VisualStyle = VisualStyle.MINIMAL,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val capabilities = remember(context) { VisualCapabilities.detect(context) }

    // What the device can run, not what was asked for. 液态玻璃 without a blur is just a
    // rounder 毛玻璃, so it steps down before the palette is even picked; a tier whose
    // blur is unavailable keeps its translucent look but loses the render effect.
    val effective = visualStyle.effectiveFor(capabilities)
    val spec = specFor(effective).let { if (capabilities.realBlur) it else it.copy(chromeBlur = null) }

    // Material You / 莫奈取色 is Android 12+ only, and a monochrome tier refuses it:
    // a wallpaper-tinted "简约" would not be monochrome at all.
    val wallpaper = dynamicColor && spec.honoursDynamicColor &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val base = when {
        wallpaper && darkTheme -> dynamicDarkColorScheme(context)
        wallpaper -> dynamicLightColorScheme(context)
        darkTheme -> spec.dark
        else -> spec.light
    }
    val scheme = spec.transform(base)

    // Paint the window from the tier itself rather than trusting the platform window
    // background: every tier then owns its own "paper", including the flat ones.
    val painted = spec.backdrop?.let { wash ->
        Modifier.background(wash(base))
    } ?: Modifier.background(SolidColor(base.background))

    CompositionLocalProvider(
        LocalVisualSpec provides spec,
        LocalVisualCapabilities provides capabilities,
        LocalBaseColorScheme provides base
    ) {
        // The shape of this composition must NOT depend on the style.
        //
        // This used to be an if/else that wrapped content in a Box for GLASS and not
        // for MATERIAL3. Switching tiers therefore moved content to a different
        // position in the tree, which discarded every remember inside it — including
        // rememberNavController() in the app shell — so changing 视觉风格 silently threw
        // the user back to the memo list and emptied the back stack.
        //
        // Only the modifier, the colour scheme and the type scale vary now; the tree
        // stays put. ThemeStyleTest pins this down on a device.
        Box(modifier = Modifier.fillMaxSize().then(painted)) {
            MaterialTheme(
                colorScheme = scheme,
                typography = spec.typography ?: Typography(),
                content = content
            )
        }
    }
}

/** Fill for cards and panels. Whether a tier wants a tint or a hairline is its business. */
@Composable
fun panelColor(elevated: Boolean = false): Color =
    LocalVisualSpec.current.panelFill(MaterialTheme.colorScheme, elevated)

/** Corner radius for cards and panels, scaled by the tier. */
@Composable
fun panelShape(radius: Dp = 16.dp): RoundedCornerShape =
    RoundedCornerShape(radius * LocalVisualSpec.current.cornerScale)

/** Tint painted over the blurred backdrop behind frosted chrome. */
@Composable
fun chromeTint(): Color {
    val base = LocalBaseColorScheme.current ?: MaterialTheme.colorScheme
    return base.surface.copy(alpha = LocalVisualSpec.current.chromeTintAlpha)
}

/** The glass lip: a hairline along the top edge of frosted chrome. */
@Composable
fun chromeHairline(): Color {
    val base = LocalBaseColorScheme.current ?: MaterialTheme.colorScheme
    return base.onSurface.copy(alpha = LocalVisualSpec.current.chromeHairlineAlpha)
}

/** Opaque background, safe to fade content into. Never the see-through glass role. */
@Composable
fun scrimColor(): Color =
    LocalBaseColorScheme.current?.background ?: MaterialTheme.colorScheme.background

/** Hairline around a panel; fully transparent when the tier asks for no decoration. */
@Composable
fun panelBorderColor(): Color {
    val alpha = LocalVisualSpec.current.panelBorderAlpha
    return if (alpha <= 0f) Color.Transparent else MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
}
