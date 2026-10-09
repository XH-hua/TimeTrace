package com.timetrace.core.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Visual tier. The name is what DataStore stores, so entries may be added but an
 * existing name must never be renamed — unknown names fall back to MATERIAL3.
 */
enum class VisualStyle { MINIMAL, MATERIAL3, GLASS, LIQUID_GLASS }

/**
 * Everything a visual tier changes, in one table.
 *
 * A tier used to be a chain of style checks inside TimeTraceTheme plus a
 * second guess of the same question inside panelColor(). A third tier written that way
 * would have meant touching every screen. Here a tier is data: a palette, an optional
 * transform over it (glass lowers surface alphas so the backdrop reads through) and the
 * few knobs the shared components ask for.
 *
 * [panelFill] is a function rather than a colour because the role that reads best for a
 * card depends on the tier: Material 3 leans on surfaceVariant, the minimal tier wants a
 * container that is barely off the background.
 */
data class VisualSpec(
    val style: VisualStyle,
    val light: ColorScheme,
    val dark: ColorScheme,
    /** Material You tinting. A monochrome tier has to refuse it. */
    val honoursDynamicColor: Boolean,
    /** Wash painted under everything. Null = flat background. */
    val backdrop: ((ColorScheme) -> Brush)? = null,
    /** Applied to the chosen scheme. The chosen scheme may come from the wallpaper. */
    val transform: (ColorScheme) -> ColorScheme = { it },
    val panelFill: (ColorScheme, Boolean) -> Color = { scheme, elevated ->
        if (elevated) scheme.surfaceVariant else scheme.surface
    },
    /** Alpha of the hairline around cards. 0 = no hairline at all. */
    val panelBorderAlpha: Float = 0f,
    /** Multiplier applied to card corner radii. 1f = the Material 3 default. */
    val cornerScale: Float = 1f,
    /** Null keeps the Material 3 type scale. */
    val typography: Typography? = null,
    /**
     * Blur radius applied to the backdrop behind floating chrome. Null means the tier
     * does not blur at all and the chrome falls back to a plain fade.
     *
     * Kept per tier rather than per surface on purpose: one recorded backdrop can only
     * carry one render effect, and the doc's 低功耗原则 asks for a small, fixed number
     * of blurred surfaces instead of one per card.
     */
    val chromeBlur: Dp? = null,
    /**
     * Blur radius for the **top** chrome specifically. Null falls back to [chromeBlur].
     *
     * The two ends of the screen are not the same surface. The bottom bar has to hold a row
     * of labels against content climbing past it, so it keeps the deepest blur the tier
     * owns. The top bar sits over a list that is mostly empty paper, and with the scrim
     * carrying legibility the blur there only has to soften what slides under it — a
     * thinner radius reads as the FAB's kind of glass rather than as a slab of frost.
     *
     * Null rather than a copied constant so the fallback is one obvious number: a tier that
     * has not thought about the top bar gets exactly the old behaviour.
     */
    val topBarBlur: Dp? = null,
    /**
     * The heavy end of the top bar's blur gradient: the bar is [topBarBlur] at the edge
     * content slides in at, then deepens to this value and stays there for the rest of the
     * panel. Null falls back to [topBarBlur] — a flat bar, i.e. the pre-gradient behaviour.
     *
     * Two radii rather than one because a bar has two jobs: the near edge has to let a card
     * be recognised as it crosses (a thin blur there), while everything above the chip row
     * has to stop reading as type at all (a heavy one). One radius can only do one of them.
     */
    val topBarHeavyBlur: Dp? = null,
    /**
     * How much of the top bar, measured from its bottom edge, the blur gradient covers.
     * 1f spends the whole panel on the ramp (the bottom bar's behaviour); the default leaves
     * the far half flat so only the strip the content actually enters through is graded.
     */
    val topBarRampFromEdge: Float = 0.5f,
    /** How strongly the frosted chrome tints the backdrop it blurs. */
    val chromeTintAlpha: Float = 0.72f,
    /**
     * Tint over the blurred backdrop behind the top chrome. Null falls back to
     * [chromeTintAlpha]. Separate from the bar's own because the FAB-style panel is a flat
     * fill: with no gradient to fade the top and bottom edges, the single alpha is the only
     * thing standing between the title and whatever card is under it.
     */
    val topTintAlpha: Float? = null,
    /**
     * The bottom bar's own tint alpha. Null falls back to [chromeTintAlpha]; 0 removes the
     * bottom bar's mask entirely, leaving only the blurred sample.
     *
     * The bar wears a full [chromeScrim] ramp rather than a flat fill, so it keeps the
     * fade that hides content at its far edge — but the mask colour it fades to is this one.
     */
    val bottomTintAlpha: Float? = null,
    /** The bottom bar's base radius. Null falls back to [chromeBlur]. */
    val bottomBarBlur: Dp? = null,
    /** The bottom bar's heavy end, same meaning as [topBarHeavyBlur]. Null means no gradient. */
    val bottomBarHeavyBlur: Dp? = null,
    /** How much of the bottom bar, from its top edge, the gradient covers. */
    val bottomBarRampFromEdge: Float = 0.5f,
    /** Alpha of the glass lip along the top edge of frosted chrome. */
    val chromeHairlineAlpha: Float = 0f,
    /**
     * Specular wash along the top of frosted chrome — light catching the glass. This is
     * one of the few things that separates 液态玻璃 from 毛玻璃 at a glance.
     */
    val chromeHighlightAlpha: Float = 0f,
    /** Tint over the blurred backdrop behind a floating button. */
    val fabScrimAlpha: Float = 0.42f
)

fun specFor(style: VisualStyle): VisualSpec = when (style) {
    VisualStyle.MINIMAL -> MinimalSpec
    VisualStyle.MATERIAL3 -> Material3Spec
    VisualStyle.GLASS -> GlassSpec
    VisualStyle.LIQUID_GLASS -> LiquidGlassSpec
}

// ---- Material 3: the branded default ------------------------------------------

private val Material3Light = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = TealOnPrimaryContainer,
    inversePrimary = DarkPrimary,
    secondary = SandSecondary,
    onSecondary = SandOnSecondary,
    secondaryContainer = SandSecondaryContainer,
    onSecondaryContainer = SandOnSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = AmberOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceTint = TealPrimary,
    surfaceBright = LightSurfaceBright,
    surfaceDim = LightSurfaceDim,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorRed,
    onError = ErrorOnRed,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer
)

private val Material3Dark = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    inversePrimary = TealPrimary,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = DarkPrimary,
    surfaceBright = DarkSurfaceBright,
    surfaceDim = DarkSurfaceDim,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkErrorRed,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val Material3Spec = VisualSpec(
    style = VisualStyle.MATERIAL3,
    light = Material3Light,
    dark = Material3Dark,
    honoursDynamicColor = true,
    // Cards keep the Material 3 habit of a tinted container rather than a border.
    panelFill = { scheme, elevated ->
        if (elevated) scheme.surfaceVariant.copy(alpha = 0.55f) else scheme.surface
    }
)

// ---- 简约: white paper, black ink, no decoration --------------------------------

private val MinimalLight = lightColorScheme(
    primary = MinimalInk,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDEDED),
    onPrimaryContainer = MinimalInk,
    inversePrimary = Color(0xFFE0E0E0),
    secondary = Color(0xFF4A4A4A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDEDED),
    onSecondaryContainer = MinimalInk,
    tertiary = Color(0xFF5C5C5C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF0F0F0),
    onTertiaryContainer = MinimalInk,
    background = Color(0xFFFFFFFF),
    onBackground = MinimalInk,
    surface = Color(0xFFFFFFFF),
    onSurface = MinimalInk,
    surfaceVariant = Color(0xFFF1F1F1),
    onSurfaceVariant = Color(0xFF666666),
    surfaceTint = MinimalInk,
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE8E8E8),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF5F5F5),
    surfaceContainerHigh = Color(0xFFEFEFEF),
    surfaceContainerHighest = Color(0xFFE9E9E9),
    inverseSurface = Color(0xFF2A2A2A),
    inverseOnSurface = Color(0xFFF5F5F5),
    outline = Color(0xFFBDBDBD),
    outlineVariant = Color(0xFFE4E4E4),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBE9E7),
    onErrorContainer = Color(0xFF601410)
)

private val MinimalDark = darkColorScheme(
    primary = Color(0xFFF2F2F2),
    onPrimary = Color(0xFF141414),
    primaryContainer = Color(0xFF262626),
    onPrimaryContainer = Color(0xFFF2F2F2),
    inversePrimary = MinimalInk,
    secondary = Color(0xFFC8C8C8),
    onSecondary = Color(0xFF1A1A1A),
    secondaryContainer = Color(0xFF232323),
    onSecondaryContainer = Color(0xFFEDEDED),
    tertiary = Color(0xFFB4B4B4),
    onTertiary = Color(0xFF1A1A1A),
    tertiaryContainer = Color(0xFF262626),
    onTertiaryContainer = Color(0xFFEDEDED),
    background = Color(0xFF0B0B0B),
    onBackground = Color(0xFFEDEDED),
    surface = Color(0xFF0B0B0B),
    onSurface = Color(0xFFEDEDED),
    surfaceVariant = Color(0xFF1B1B1B),
    onSurfaceVariant = Color(0xFFA6A6A6),
    surfaceTint = Color(0xFFF2F2F2),
    surfaceBright = Color(0xFF2C2C2C),
    surfaceDim = Color(0xFF0B0B0B),
    surfaceContainerLowest = Color(0xFF060606),
    surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF171717),
    surfaceContainerHigh = Color(0xFF1F1F1F),
    surfaceContainerHighest = Color(0xFF262626),
    inverseSurface = Color(0xFFEDEDED),
    inverseOnSurface = Color(0xFF141414),
    outline = Color(0xFF4A4A4A),
    outlineVariant = Color(0xFF2A2A2A),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF38000A),
    errorContainer = Color(0xFF5C1A1A),
    onErrorContainer = Color(0xFFFFDAD6)
)

/**
 * Slightly tighter and firmer than the Material 3 scale. Type is the only ornament the
 * minimal tier keeps, so the headings do the work the tinted containers used to do.
 */
private val MinimalTypography = Typography().let { base ->
    base.copy(
        headlineSmall = base.headlineSmall.copy(fontSize = 22.sp, fontWeight = FontWeight.Medium),
        titleLarge = base.titleLarge.copy(
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp
        ),
        labelSmall = base.labelSmall.copy(letterSpacing = 0.3.sp)
    )
}

private val MinimalSpec = VisualSpec(
    style = VisualStyle.MINIMAL,
    light = MinimalLight,
    dark = MinimalDark,
    // Wallpaper tinting would fight the whole point of a monochrome tier.
    honoursDynamicColor = false,
    panelFill = { scheme, elevated ->
        if (elevated) scheme.surfaceContainerLow else scheme.surface
    },
    panelBorderAlpha = 0.14f,
    // 16dp cards become 12dp: less rounding reads as less decoration.
    cornerScale = 0.75f,
    typography = MinimalTypography
)

// ---- 毛玻璃: the branded palette behind translucent panels ----------------------

private val GlassSpec = VisualSpec(
    style = VisualStyle.GLASS,
    light = Material3Light,
    dark = Material3Dark,
    honoursDynamicColor = true,
    backdrop = ::glassBackdrop,
    transform = ::glassSurfaces,
    panelFill = { scheme, elevated ->
        if (elevated) {
            scheme.surfaceVariant.copy(alpha = 0.38f)
        } else {
            scheme.surface.copy(alpha = 0.55f)
        }
    },
    panelBorderAlpha = 0.12f,
    // Frosting the bar is what makes this tier different from a tinted rectangle.
    //
    // The tint has to be this opaque for a reason that is easy to get wrong: the panel is
    // translucent, so the *sharp* content scrolling behind it keeps showing through. With
    // a light tint the blurred sample is there but invisible under the live pixels, and
    // the bar looks like an ordinary translucent panel. Letting the blur carry the texture
    // and the tint carry the opacity is what actually reads as frosted.
    //
    // 44dp 是"不指定任何专用半径"时的兜底值；本轮顶栏/底栏都显式给了自己的数
    // （35dp → 底栏重端 50dp），所以这条现在只服务于没有单独设置的表面（比如 FAB）。
    chromeBlur = 44.dp,
    // 顶栏与底栏现在同一套做法：两段式渐变模糊。底栏 35dp → 50dp，顶栏 35dp → 35dp
    // （用户这轮把两者模糊都定成 35，底栏的重端定成 50）。渐变带都占栏高的一半，
    // 顶栏从下沿往上、底栏从上沿往下。
    topBarBlur = 35.dp,
    topBarHeavyBlur = 35.dp,
    topBarRampFromEdge = 0.5f,
    // 底栏同款渐变：上沿 35dp → 50dp 后恒定，渐变占上半，下半恒定。
    bottomBarBlur = 35.dp,
    bottomBarHeavyBlur = 50.dp,
    bottomBarRampFromEdge = 0.5f,
    // Light enough that the Gaussian blur is what you see, solid enough that the row of
    // labels keeps its contrast against whatever is scrolling by.
    chromeTintAlpha = 0.78f,
    // 顶栏与底栏遮罩都定为 30%（用户这一轮的指定值）；调参面板可临时改，不写入档位。
    topTintAlpha = 0.30f,
    bottomTintAlpha = 0.30f,
    // No lip: the bar is meant to dissolve into the page, and a hairline on top of a
    // gradient read as a seam.
    chromeHairlineAlpha = 0f,
    fabScrimAlpha = 0.55f
)

// ---- 液态玻璃: 毛玻璃 with more depth ------------------------------------------

private val LiquidGlassSpec = VisualSpec(
    style = VisualStyle.LIQUID_GLASS,
    light = Material3Light,
    dark = Material3Dark,
    honoursDynamicColor = true,
    backdrop = ::glassBackdrop,
    transform = ::liquidSurfaces,
    panelFill = { scheme, elevated ->
        if (elevated) {
            scheme.surfaceVariant.copy(alpha = 0.22f)
        } else {
            scheme.surface.copy(alpha = 0.34f)
        }
    },
    // A brighter lip and rounder corners are what read as "liquid" next to plain glass:
    // light catching an edge, and a surface with some thickness to it.
    panelBorderAlpha = 0.24f,
    cornerScale = 1.3f,
    chromeBlur = 56.dp,
    // Same two-stage treatment as 毛玻璃, but a step lighter throughout: the clearer of the
    // two tiers is supposed to stay recognisable as the clearer one.
    topBarBlur = 35.dp,
    topBarHeavyBlur = 35.dp,
    topBarRampFromEdge = 0.5f,
    // Same graded blur on this tier's bottom bar as on 毛玻璃's; the tier still separates
    // itself with its lip, its highlight and its thinner tint.
    bottomBarBlur = 35.dp,
    bottomBarHeavyBlur = 50.dp,
    bottomBarRampFromEdge = 0.5f,
    // Deliberately much clearer than 毛玻璃: the two tiers have to be told apart at a
    // glance, so this one is "clear glass" (thin scrim, strong highlight, wide blur) and
    // the other is "matte frost" (solid scrim, narrow blur).
    chromeTintAlpha = 0.62f,
    topTintAlpha = 0.30f,
    bottomTintAlpha = 0.30f,
    chromeHairlineAlpha = 0.34f,
    chromeHighlightAlpha = 0.30f,
    fabScrimAlpha = 0.42f
)

/**
 * Even thinner than the glass tier, because the blur is doing the work now. Deepening
 * the alphas here would just make the backdrop pointless.
 */
private fun liquidSurfaces(base: ColorScheme): ColorScheme = base.copy(
    background = base.background.copy(alpha = 0.22f),
    surface = base.surface.copy(alpha = 0.40f),
    surfaceVariant = base.surfaceVariant.copy(alpha = 0.34f)
)

/**
 * Diagonal wash the glass panels sit on. Every stop is opaque, so the window is always
 * fully painted; the tint is mixed into the background rather than layered over it.
 */
private fun glassBackdrop(scheme: ColorScheme): Brush {
    val top = lerp(scheme.background, scheme.primaryContainer, 0.55f)
    val bottom = lerp(scheme.background, scheme.tertiaryContainer, 0.45f)
    return Brush.verticalGradient(listOf(top, scheme.background, bottom))
}

/**
 * Lowers the alpha of the flat surfaces so the backdrop reads through them. Scaffold,
 * Surface and the app bars all paint from these roles, so one change frosts the whole
 * app instead of a hand-picked handful of screens.
 *
 * This is the doc's degraded tier — 半透明纯色替代模糊, no real backdrop blur — which is
 * what keeps frame times flat on mid and low tier devices.
 */
private fun glassSurfaces(base: ColorScheme): ColorScheme = base.copy(
    background = base.background.copy(alpha = 0.30f),
    surface = base.surface.copy(alpha = 0.55f),
    surfaceVariant = base.surfaceVariant.copy(alpha = 0.50f)
)
