package com.timetrace.core.ui.theme

import android.os.Build
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.graphics.drawscope.clipRect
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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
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
 * The wallpaper accent when 动态取色 is switched on, or null otherwise.
 *
 * Deliberately independent of whether the current tier *uses* dynamic colour: the sync
 * banner has one line the user explicitly wants wallpaper-tinted even on a monochrome
 * tier. Everything else should keep reading the tier's MaterialTheme.colorScheme.
 */
val LocalDynamicAccent = staticCompositionLocalOf<Color?> { null }
/** User-selected outline/action accent, independent of the surrounding surface palette. */
val LocalThemeAccent = staticCompositionLocalOf { Color(0xFF006A60) }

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
    dynamicColor: Boolean = false,
    visualStyle: VisualStyle = VisualStyle.LIQUID_GLASS,
    brandPalette: String = "LAVENDER",
    brandAccent: String = "AUTO",
    sakuraBackground: Boolean = false,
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
    val sourceScheme = rememberBaseScheme(context, darkTheme, wallpaper, spec)
    val base = if (!wallpaper && spec.style != VisualStyle.MINIMAL) {
        applyBrandPalette(sourceScheme, brandPalette, darkTheme)
    } else sourceScheme
    val accentBase = if (brandAccent == "AUTO" || spec.style == VisualStyle.MINIMAL) base else applyAccent(base, brandAccent, darkTheme)
    val selectedAccent = accentBase.primary
    val scheme = spec.transform(accentBase)

    // A wallpaper accent even when the tier itself refuses wallpaper tinting (简约), for
    // the one status line that asked to follow 动态取色. Cached per light/dark, not per
    // frame.
    val dynamicAccent: Color? = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        remember(darkTheme) {
            val dynamic = if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            dynamic.primary
        }
    } else {
        null
    }

    // Paint the window from the tier itself rather than trusting the platform window
    // background: every tier then owns its own "paper", including the flat ones.
    val painted = paperModifier(spec, base)

    val pageBackdropHost = remember { PageBackdropHost() }
    CompositionLocalProvider(
        LocalVisualSpec provides spec,
        LocalVisualCapabilities provides capabilities,
        LocalBaseColorScheme provides base,
        LocalDynamicAccent provides dynamicAccent,
        LocalFlowers provides if (sakuraBackground) selectedAccent.copy(alpha = if (darkTheme) 0.15f else 0.12f) else Color.Unspecified,
        LocalThemeAccent provides selectedAccent,
        LocalPageBackdropHost provides pageBackdropHost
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

private fun applyAccent(base: ColorScheme, accentName: String, dark: Boolean): ColorScheme {
    val accent = when (accentName) {
        "CORAL" -> if (dark) Color(0xFFFFB4A8) else Color(0xFFB3261E)
        "ROSE" -> if (dark) Color(0xFFFFB1C0) else Color(0xFFAD3656)
        "INDIGO" -> if (dark) Color(0xFFBEC2FF) else Color(0xFF4E55A6)
        "CYAN" -> if (dark) Color(0xFF9EDAFF) else Color(0xFF006A8A)
        "AMBER" -> if (dark) Color(0xFFFFC27A) else Color(0xFF805400)
        else -> return base
    }
    val onAccent = if (dark) Color(0xFF32110C) else Color.White
    val container = if (dark) accent.copy(alpha = 0.30f).compositeOver(base.surfaceContainerHigh)
    else accent.copy(alpha = 0.14f).compositeOver(base.surfaceContainerLow)
    val onContainer = if (dark) Color(0xFFFFE1DC) else accent
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        inversePrimary = accent,
        surfaceTint = accent,
        outline = accent.copy(alpha = if (dark) 0.72f else 0.62f)
    )
}

private data class PaletteRoles(
    val primary: Color, val onPrimary: Color, val primaryContainer: Color, val onPrimaryContainer: Color,
    val secondary: Color, val onSecondary: Color, val secondaryContainer: Color, val onSecondaryContainer: Color,
    val tertiary: Color, val onTertiary: Color, val tertiaryContainer: Color, val onTertiaryContainer: Color,
    val background: Color, val surfaceVariant: Color, val onSurfaceVariant: Color
)

private fun applyBrandPalette(base: ColorScheme, name: String, dark: Boolean): ColorScheme {
    val card = when (name) {
        "TEAL" -> if (dark) Color(0xFF192526) else Color(0xFFE9F4F2)
        "SAKURA" -> if (dark) Color(0xFF271D24) else Color(0xFFFAEDF3)
        "AMBER" -> if (dark) Color(0xFF26231D) else Color(0xFFF5EFE4)
        else -> null
    }
    val r = when (name) {
        "TEAL" -> PaletteRoles(
            if (dark) Color(0xFF8EDBD0) else Color(0xFF326F69), base.onPrimary,
            if (dark) Color(0xFF274944) else Color(0xFFD1EBE7), base.onPrimaryContainer,
            base.secondary, base.onSecondary, base.secondaryContainer, base.onSecondaryContainer,
            base.tertiary, base.onTertiary, base.tertiaryContainer, base.onTertiaryContainer,
            if (dark) Color(0xFF0F1718) else Color(0xFFF3FAF9), base.surfaceVariant, base.onSurfaceVariant
        )
        "SAKURA" -> if (dark) PaletteRoles(
            Color(0xFFEFB2CA), Color(0xFF5B1230), Color(0xFF65374B), Color(0xFFFFD9E5),
            Color(0xFFE4BFCB), Color(0xFF402832), Color(0xFF593D48), Color(0xFFF2DCE3),
            Color(0xFFEAC28F), Color(0xFF402D12), Color(0xFF5A431F), Color(0xFFFFDDB0),
            Color(0xFF191217), Color(0xFF514047), Color(0xFFD9C1CA)
        ) else PaletteRoles(
            Color(0xFF96536F), Color.White, Color(0xFFFFD9E5), Color(0xFF3D071E),
            Color(0xFF765660), Color.White, Color(0xFFF2DCE3), Color(0xFF2C151D),
            Color(0xFF805B2E), Color.White, Color(0xFFFFDDB0), Color(0xFF2A1800),
            Color(0xFFFFF7FA), Color(0xFFF0DDE3), Color(0xFF514148)
        )
        "LAVENDER" -> if (dark) PaletteRoles(
            Color(0xFFCBB8FF), Color(0xFF30215B), Color(0xFF493878), Color(0xFFE7DDFF),
            Color(0xFFC8C0DD), Color(0xFF302D3B), Color(0xFF474252), Color(0xFFE4DFF2),
            Color(0xFFE5B9C8), Color(0xFF402832), Color(0xFF593D48), Color(0xFFFFD9E4),
            Color(0xFF12111A), Color(0xFF454252), Color(0xFFC8C2D5)
        ) else PaletteRoles(
            Color(0xFF6650A4), Color.White, Color(0xFFE9DDFF), Color(0xFF211047),
            Color(0xFF5F5A71), Color.White, Color(0xFFE4DFF2), Color(0xFF1C1A27),
            Color(0xFF805666), Color.White, Color(0xFFFFD9E4), Color(0xFF2D151F),
            Color(0xFFFAF7FF), Color(0xFFE6E0F0), Color(0xFF484456)
        )
        "AMBER" -> if (dark) PaletteRoles(
            Color(0xFFE7CB98), Color(0xFF482900), Color(0xFF53432B), Color(0xFFF3E1C2),
            Color(0xFFD3C2AE), Color(0xFF382F25), Color(0xFF50463A), Color(0xFFF0E0CD),
            Color(0xFFC3D0A0), Color(0xFF293315), Color(0xFF3E4928), Color(0xFFDFEABD),
            Color(0xFF181612), Color(0xFF4E4438), Color(0xFFD4C4AF)
        ) else PaletteRoles(
            Color(0xFF806239), Color.White, Color(0xFFF3E1C2), Color(0xFF2D1600),
            Color(0xFF6A5B4A), Color.White, Color(0xFFF0E0CD), Color(0xFF241A10),
            Color(0xFF56633B), Color.White, Color(0xFFDFEABD), Color(0xFF171F08),
            Color(0xFFFCF9F3), Color(0xFFEDE0D0), Color(0xFF51463A)
        )
        else -> return base
    }
    val surface = card ?: r.background
    val palette = base.copy(
        primary = r.primary, onPrimary = r.onPrimary, primaryContainer = r.primaryContainer,
        onPrimaryContainer = r.onPrimaryContainer, secondary = r.secondary, onSecondary = r.onSecondary,
        secondaryContainer = r.secondaryContainer, onSecondaryContainer = r.onSecondaryContainer,
        tertiary = r.tertiary, onTertiary = r.onTertiary, tertiaryContainer = r.tertiaryContainer,
        onTertiaryContainer = r.onTertiaryContainer, background = r.background, surface = surface,
        onBackground = if (dark) Color(0xFFEDEBEF) else Color(0xFF201F23),
        onSurface = if (dark) Color(0xFFEDEBEF) else Color(0xFF201F23),
        surfaceVariant = r.surfaceVariant, onSurfaceVariant = r.onSurfaceVariant,
        surfaceTint = r.primary,
        surfaceBright = if (dark) Color(0xFF393039) else Color(0xFFFFFBFC),
        surfaceDim = if (dark) Color(0xFF151015) else Color(0xFFE8DDE1),
        surfaceContainerLowest = if (dark) Color(0xFF100B0F) else Color.White,
        surfaceContainerLow = if (dark) Color(0xFF21181D) else surface.copy(alpha = 0.72f).compositeOver(r.background),
        surfaceContainer = if (dark) Color(0xFF261D22) else r.surfaceVariant.copy(alpha = 0.45f).compositeOver(r.background),
        surfaceContainerHigh = if (dark) Color(0xFF30262C) else r.surfaceVariant.copy(alpha = 0.68f).compositeOver(r.background),
        surfaceContainerHighest = if (dark) Color(0xFF3A3036) else r.surfaceVariant
    )
    if (card == null) return palette
    fun tone(amount: Float) = r.primary.copy(alpha = amount).compositeOver(card)
    return palette.copy(
        surfaceBright = if (dark) tone(0.15f) else r.background,
        surfaceDim = if (dark) r.background else tone(0.12f),
        surfaceContainerLowest = if (dark) r.background else Color.White,
        surfaceContainerLow = card.copy(alpha = 0.55f).compositeOver(r.background),
        surfaceContainer = card, surfaceContainerHigh = tone(0.06f), surfaceContainerHighest = tone(0.12f)
    )
}

/** Opaque Apple-style elevated dialog surface (always alpha = 1f, never muddy translucent). */
@Composable
fun dialogContainerColor(): Color {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.onSurface.luminance() > 0.5f
    val base = scheme.surfaceContainerHigh.copy(alpha = 1f)
    return if (dark) {
        lerp(Color(0xFF1E1F24), base, 0.35f)
    } else {
        lerp(Color.White, base, 0.16f)
    }
}

/** Standard crisp rounded shape for all app dialogs and pickers. */
fun dialogShape(): RoundedCornerShape = RoundedCornerShape(28.dp)

private val LocalFlowers = staticCompositionLocalOf { Color.Unspecified }

/**
 * Paint once over opaque content, inside its shared recording and below controls.
 * Leave the full paper behind system icons even while a list scrolls behind the glass.
 */
@Composable
fun Modifier.decoratePage(protectStatus: Boolean = false, protectNavigation: Boolean = false): Modifier {
    val status = if (protectStatus) WindowInsets.statusBars else null
    val navigation = if (protectNavigation) WindowInsets.navigationBars else null
    val page = if (status == null && navigation == null) this else drawWithContent {
        val top = status?.getTop(this)?.toFloat() ?: 0f
        val bottom = size.height - (navigation?.getBottom(this) ?: 0)
        clipRect(top = top, bottom = maxOf(top, bottom)) { this@drawWithContent.drawContent() }
    }
    return page.flowers(LocalFlowers.current)
}

private fun Modifier.flowers(line: Color): Modifier =
    if (line == Color.Unspecified) this else drawWithContent {
        drawContent()
        val stroke = 1.5.dp.toPx()
        val branch = Path().apply {
            moveTo(size.width * 0.82f, 0f)
            cubicTo(size.width * 0.72f, size.height * 0.12f, size.width * 0.94f, size.height * 0.19f, size.width, size.height * 0.28f)
            moveTo(size.width * 0.88f, size.height * 0.12f)
            cubicTo(size.width * 0.80f, size.height * 0.20f, size.width * 0.74f, size.height * 0.27f, size.width * 0.65f, size.height * 0.32f)
        }
        drawPath(branch, line, style = Stroke(stroke))
        fun blossom(cx: Float, cy: Float, radius: Float) {
            for (i in 0 until 5) {
                val angle = i * (2f * Math.PI.toFloat() / 5f)
                val x = cx + kotlin.math.cos(angle) * radius * 0.62f
                val y = cy + kotlin.math.sin(angle) * radius * 0.62f
                drawCircle(line, radius * 0.40f, Offset(x, y), style = Stroke(stroke))
            }
            drawCircle(line, radius * 0.17f, Offset(cx, cy), style = Stroke(stroke))
        }
        blossom(size.width * 0.83f, size.height * 0.115f, 22.dp.toPx())
        blossom(size.width * 0.70f, size.height * 0.27f, 18.dp.toPx())
        blossom(size.width * 0.93f, size.height * 0.24f, 16.dp.toPx())
        drawLine(line, Offset(0f, size.height * 0.78f), Offset(size.width * 0.20f, size.height), stroke)
        blossom(size.width * 0.12f, size.height * 0.86f, 19.dp.toPx())
    }

/**
 * The palette a tier would use, before its transform. Remembered: a colour scheme is a large
 * object, and one is built from the wallpaper on every recomposition otherwise.
 */
@Composable
private fun rememberBaseScheme(
    context: android.content.Context,
    darkTheme: Boolean,
    wallpaper: Boolean,
    spec: VisualSpec
): ColorScheme = remember(darkTheme, wallpaper, spec) {
    if (wallpaper && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else if (darkTheme) spec.dark else spec.light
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
    return then(paperModifier(spec, base))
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

/**
 * Whether the frosted panels should blur with a hand-drawn downsample pyramid rather than the
 * platform's `RenderEffect`.
 *
 * A diagnostic with an A/B switch, not a look: the point is to be able to flip between the two
 * implementations on the device that flickers and see which one is still moving. See
 * `Backdrop.kt` and HANDOFF 40.4.
 */
@Composable
fun downsampledFrost(): Boolean = LocalVisualTuning.current?.downsampleBlur ?: false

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
    return if (alpha <= 0f) Color.Transparent else LocalThemeAccent.current.copy(alpha = 0.18f)
}
