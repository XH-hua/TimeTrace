package com.timetrace.core.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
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
    // Remembered because a colour scheme is a large object and one is built from the
    // wallpaper on every recomposition otherwise; the animated scheme below diffs against
    // these values, so building them fresh is pure waste.
    val base = remember(darkTheme, wallpaper, spec) {
        when {
            wallpaper && darkTheme -> dynamicDarkColorScheme(context)
            wallpaper -> dynamicLightColorScheme(context)
            darkTheme -> spec.dark
            else -> spec.light
        }
    }
    val scheme = animatedColorScheme(spec.transform(base))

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

/**
 * Tweens every colour role from the scheme that was in force to the one that is now.
 *
 * Switching 主题 from 浅色 to 深色 used to cut from white to near-black in a single frame,
 * which is the most violent thing this app does — worse than any missing animation. So the
 * *roles* are animated rather than the composition: crossfading two theme trees would
 * compose the app shell twice, and the second shell would own a second `NavHost`, so the
 * user's place in the back stack (and every `remember` under it) would be thrown away at the
 * end of the fade. One tree, forty-odd colours moving.
 *
 * The list below is exactly what this app's own palettes set — see `Material3Light` /
 * `Material3Dark` in Styles.kt. Material's remaining roles (`*Fixed`, `scrim`) are identical
 * in every tier and every mode, so there is nothing to tween there.
 *
 * Cost, stated plainly: this sits above the whole app, so the 240ms costs ~14 frames of
 * full-tree recomposition. That is affordable for a change a user makes once, and it is why
 * nothing shorter-lived is allowed to move colours at this level.
 */
@Composable
private fun animatedColorScheme(target: ColorScheme): ColorScheme = target.copy(
    primary = animatedRole(target.primary, "primary"),
    onPrimary = animatedRole(target.onPrimary, "onPrimary"),
    primaryContainer = animatedRole(target.primaryContainer, "primaryContainer"),
    onPrimaryContainer = animatedRole(target.onPrimaryContainer, "onPrimaryContainer"),
    inversePrimary = animatedRole(target.inversePrimary, "inversePrimary"),
    secondary = animatedRole(target.secondary, "secondary"),
    onSecondary = animatedRole(target.onSecondary, "onSecondary"),
    secondaryContainer = animatedRole(target.secondaryContainer, "secondaryContainer"),
    onSecondaryContainer = animatedRole(target.onSecondaryContainer, "onSecondaryContainer"),
    tertiary = animatedRole(target.tertiary, "tertiary"),
    onTertiary = animatedRole(target.onTertiary, "onTertiary"),
    tertiaryContainer = animatedRole(target.tertiaryContainer, "tertiaryContainer"),
    onTertiaryContainer = animatedRole(target.onTertiaryContainer, "onTertiaryContainer"),
    background = animatedRole(target.background, "background"),
    onBackground = animatedRole(target.onBackground, "onBackground"),
    surface = animatedRole(target.surface, "surface"),
    onSurface = animatedRole(target.onSurface, "onSurface"),
    surfaceVariant = animatedRole(target.surfaceVariant, "surfaceVariant"),
    onSurfaceVariant = animatedRole(target.onSurfaceVariant, "onSurfaceVariant"),
    surfaceTint = animatedRole(target.surfaceTint, "surfaceTint"),
    surfaceBright = animatedRole(target.surfaceBright, "surfaceBright"),
    surfaceDim = animatedRole(target.surfaceDim, "surfaceDim"),
    surfaceContainerLowest = animatedRole(target.surfaceContainerLowest, "surfaceContainerLowest"),
    surfaceContainerLow = animatedRole(target.surfaceContainerLow, "surfaceContainerLow"),
    surfaceContainer = animatedRole(target.surfaceContainer, "surfaceContainer"),
    surfaceContainerHigh = animatedRole(target.surfaceContainerHigh, "surfaceContainerHigh"),
    surfaceContainerHighest = animatedRole(target.surfaceContainerHighest, "surfaceContainerHighest"),
    inverseSurface = animatedRole(target.inverseSurface, "inverseSurface"),
    inverseOnSurface = animatedRole(target.inverseOnSurface, "inverseOnSurface"),
    outline = animatedRole(target.outline, "outline"),
    outlineVariant = animatedRole(target.outlineVariant, "outlineVariant"),
    error = animatedRole(target.error, "error"),
    onError = animatedRole(target.onError, "onError"),
    errorContainer = animatedRole(target.errorContainer, "errorContainer"),
    onErrorContainer = animatedRole(target.onErrorContainer, "onErrorContainer")
)

/** One role, moving on the app's screen-length timing. Collapses to a cut under 减少动效. */
@Composable
private fun animatedRole(wanted: Color, label: String): Color {
    val motion = LocalMotion.current
    return animateColorAsState(
        targetValue = wanted,
        animationSpec = motion.tween(MotionDurations.SCREEN, MotionEasing.Standard),
        label = label
    ).value
}

/** Fill for cards and panels. Whether a tier wants a tint or a hairline is its business. */@Composable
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
 * Blur radius for the **top** chrome. Falls back to [chromeBlurRadius] on a tier that has not
 * picked one of its own, and is null exactly when the tier does not blur at all — callers
 * that already branch on [chromeBlurRadius] can keep doing so.
 */
@Composable
fun topBarBlurRadius(): Dp? {
    val spec = LocalVisualSpec.current
    val base = spec.topBarBlur ?: spec.chromeBlur ?: return null
    return tuned(LocalVisualTuning.current?.topBlur ?: -1f, base.value).dp
}

/**
 * Blur radius for the **bottom** chrome. Falls back to [chromeBlurRadius] on a tier that has
 * not picked one of its own, and is null exactly when the tier does not blur at all.
 */
@Composable
fun bottomBarBlurRadius(): Dp? {
    val spec = LocalVisualSpec.current
    val base = spec.bottomBarBlur ?: spec.chromeBlur ?: return null
    return tuned(LocalVisualTuning.current?.bottomBlur ?: -1f, base.value).dp
}

/** Blur radius for a frosted floating button. Null when the tier does not blur at all. */
@Composable
fun fabBlurRadius(): Dp? {
    val spec = LocalVisualSpec.current
    val base = spec.chromeBlur ?: return null
    return tuned(LocalVisualTuning.current?.fabBlur ?: -1f, base.value).dp
}

/**
 * The heavy end of a bar's blur gradient. Null means the tier asks for no gradient (or no
 * blur at all), in which case the bar stays flat at its own base radius.
 *
 * Both bars are graded the same way, so the two entry points differ only in which pair of
 * numbers they read.
 */
@Composable
fun topBarHeavyBlurRadius(): Dp? {
    val spec = LocalVisualSpec.current
    if (spec.chromeBlur == null) return null
    val base = spec.topBarHeavyBlur ?: return null
    val heavy = tuned(LocalVisualTuning.current?.topHeavyBlur ?: -1f, base.value)
    return maxOf(heavy, (spec.topBarBlur ?: spec.chromeBlur).value).dp
}

@Composable
fun bottomBarHeavyBlurRadius(): Dp? {
    val spec = LocalVisualSpec.current
    if (spec.chromeBlur == null) return null
    val base = spec.bottomBarHeavyBlur ?: return null
    val heavy = tuned(LocalVisualTuning.current?.bottomHeavyBlur ?: -1f, base.value)
    return maxOf(heavy, (spec.bottomBarBlur ?: spec.chromeBlur).value).dp
}

/**
 * The top bar's gradient, or null when the tier does not grade its blur. The gradient is
 * confined to [VisualSpec.topBarRampFromEdge] of the panel measured from [lightestAt], which
 * is what keeps the title area uniformly deep while the entry strip is graded.
 */
@Composable
fun topBarBlurRamp(lightestAt: ChromeEdge): ChromeRamp? {
    if (topBarHeavyBlurRadius() == null) return null
    val fraction = tuned(
        LocalVisualTuning.current?.topRampFromEdge ?: -1f,
        LocalVisualSpec.current.topBarRampFromEdge
    )
    return ChromeRamp(lightestAt = lightestAt, fromEdgeFraction = fraction)
}

/** The bottom bar's gradient. Same shape as the top bar's, its own numbers. */
@Composable
fun bottomBarBlurRamp(lightestAt: ChromeEdge): ChromeRamp? {
    if (bottomBarHeavyBlurRadius() == null) return null
    val fraction = tuned(
        LocalVisualTuning.current?.bottomRampFromEdge ?: -1f,
        LocalVisualSpec.current.bottomBarRampFromEdge
    )
    return ChromeRamp(lightestAt = lightestAt, fromEdgeFraction = fraction)
}

/**
 * Tint painted over the blurred backdrop behind frosted chrome. [lightestAt] names the edge
 * the content slides in at, and that is the end the fill is thinnest: the far end is where
 * the type sits and where the bar has to stay legible.
 */
@Composable
fun chromeFill(lightestAt: ChromeEdge): Brush {
    val base = LocalBaseColorScheme.current ?: MaterialTheme.colorScheme
    val spec = LocalVisualSpec.current
    val tuning = LocalVisualTuning.current
    val solid = when (lightestAt) {
        ChromeEdge.BOTTOM -> tuning?.let { tuned(it.topTintAlpha, spec.topTintAlpha ?: spec.chromeTintAlpha) }
            ?: (spec.topTintAlpha ?: spec.chromeTintAlpha)
        ChromeEdge.TOP -> tuning?.let { tuned(it.bottomTintAlpha, spec.bottomTintAlpha ?: spec.chromeTintAlpha) }
            ?: (spec.bottomTintAlpha ?: spec.chromeTintAlpha)
    }
    // 0.45 at the light edge, 1 at the far one: the same ratio the bar's ramp has always
    // used, now expressed once for both ends of the screen.
    val faded = solid * 0.45f
    val stops = when (lightestAt) {
        // Content climbs out from under the bottom bar through its top edge.
        ChromeEdge.TOP -> arrayOf(
            0f to base.surface.copy(alpha = faded),
            0.42f to base.surface.copy(alpha = faded),
            0.70f to base.surface.copy(alpha = solid),
            1f to base.surface.copy(alpha = solid)
        )
        // Content emerges from under the top bar through its bottom edge; the bar's own
        // top edge is the far end and stays solid behind the title.
        ChromeEdge.BOTTOM -> arrayOf(
            0f to base.surface.copy(alpha = solid),
            0.30f to base.surface.copy(alpha = solid),
            0.58f to base.surface.copy(alpha = faded),
            1f to base.surface.copy(alpha = faded)
        )
    }
    return Brush.verticalGradient(colorStops = stops)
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
    val alpha = tuned(
        LocalVisualTuning.current?.fabTintAlpha ?: -1f,
        LocalVisualSpec.current.fabScrimAlpha
    )
    return base.surface.copy(alpha = alpha)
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
