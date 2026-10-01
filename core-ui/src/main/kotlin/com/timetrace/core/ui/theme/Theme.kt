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
import androidx.compose.ui.graphics.Brush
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
    val painted = paperModifier(spec, base)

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

/**
 * The tier's paper as a modifier, for surfaces that have to repaint it themselves.
 *
 * Frosted chrome needs this: it samples a recording of the content, and that recording
 * has to be opaque or the live pixels underneath win against the blur. Repainting the
 * paper inside the recorded node is what makes it opaque — it is the same wash the theme
 * already painted, so nothing looks different.
 */
@Composable
fun Modifier.tierPaper(): Modifier {
    val spec = LocalVisualSpec.current
    val base = LocalBaseColorScheme.current ?: MaterialTheme.colorScheme
    return paperModifier(spec, base)
}

private fun paperModifier(spec: VisualSpec, base: ColorScheme): Modifier =
    Modifier.background(spec.backdrop?.invoke(base) ?: SolidColor(base.background))

/** Blur radius for frosted chrome, or null on a tier (or device) without real blur. */
@Composable
fun chromeBlurRadius(): Dp? = LocalVisualSpec.current.chromeBlur

/**
 * The chrome's blur ramp for this tier, or null when it blurs flat — or not at all.
 * [lightestAt] names the edge the content emerges from, which is the end that stays
 * legible: a bottom bar is lightest along its top edge, a top bar along its bottom one.
 */
@Composable
fun chromeBlurRamp(lightestAt: ChromeEdge): ChromeRamp? =
    if (LocalVisualSpec.current.chromeBlur == null) null else ChromeRamp(lightestAt = lightestAt)

/** Tint painted over the blurred backdrop behind frosted chrome. */
@Composable
fun chromeTint(): Color {
    val base = LocalBaseColorScheme.current ?: MaterialTheme.colorScheme
    return base.surface.copy(alpha = LocalVisualSpec.current.chromeTintAlpha)
}

/**
 * Legibility scrim for the bottom bar. Clear at the top edge — that is where the blur is
 * supposed to be visible — and solid by the row of labels, so the bar keeps reading as a
 * bar instead of as a window.
 */
@Composable
fun chromeScrim(): Brush {
    val tint = chromeTint()
    return Brush.verticalGradient(
        colorStops = arrayOf(
            0f to Color.Transparent,
            // Stay clear through the upper half so the blur is actually visible, then come
            // on fast enough that the row of labels sits on something solid.
            0.42f to tint.copy(alpha = tint.alpha * 0.45f),
            0.70f to tint,
            1f to tint
        )
    )
}

/**
 * Legibility scrim for the top chrome: [chromeScrim] read bottom-to-top, stop for stop.
 *
 * The two bars are meant to be the same object seen from opposite ends of the screen, so
 * they must not drift apart — the tint is solid where the type sits (behind the title up
 * here, behind the row of labels down there) and clear at the edge the content slides in
 * at, which is where the blur is supposed to be visible. The chip row is drawn with real
 * chip surfaces, so it does not need the tint to hold it up either.
 */
@Composable
fun chromeTopScrim(): Brush {
    val tint = chromeTint()
    return Brush.verticalGradient(
        colorStops = arrayOf(
            0f to tint,
            0.30f to tint,
            0.58f to tint.copy(alpha = tint.alpha * 0.45f),
            1f to Color.Transparent
        )
    )
}

/** The glass lip. Null when the tier asks for none — 毛玻璃 does. */
@Composable
fun chromeHairlineOrNull(): Color? {
    val alpha = LocalVisualSpec.current.chromeHairlineAlpha
    if (alpha <= 0f) return null
    val base = LocalBaseColorScheme.current ?: MaterialTheme.colorScheme
    return base.onSurface.copy(alpha = alpha)
}

/** Specular wash along the top of frosted chrome; null for tiers without one. */
@Composable
fun chromeHighlight(): Brush? {
    val alpha = LocalVisualSpec.current.chromeHighlightAlpha
    return if (alpha <= 0f) {
        null
    } else {
        Brush.verticalGradient(listOf(Color.White.copy(alpha = alpha), Color.Transparent))
    }
}

/** Tint for a frosted floating button: lighter than the bar, since it is small. */
@Composable
fun fabTint(): Color {
    val base = LocalBaseColorScheme.current ?: MaterialTheme.colorScheme
    return base.surface.copy(alpha = LocalVisualSpec.current.fabScrimAlpha)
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
