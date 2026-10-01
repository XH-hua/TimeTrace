package com.timetrace.core.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

/** Visual tier, mirroring 设备分级 in the design doc. */
enum class VisualStyle { MATERIAL3, GLASS }

val LocalVisualStyle = staticCompositionLocalOf { VisualStyle.MATERIAL3 }

/**
 * The untouched colour scheme. The glass tier lowers the alpha of some roles so the
 * backdrop shows through, but a bottom-bar fade or a scrim still has to be able to
 * actually hide the content sliding under it, so those read the base instead.
 */
val LocalBaseColorScheme = staticCompositionLocalOf<ColorScheme?> { null }

/**
 * How much room scrolling tab content must leave at the bottom so its last row stays
 * reachable. The navigation bar floats over the content — that is what lets items slide
 * under the fade — so each list reserves the space itself instead of the shell cutting
 * the content short with padding.
 */
val LocalBottomBarInset = compositionLocalOf { 0.dp }

private val LightScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = TealOnPrimaryContainer,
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
    outline = LightOutline,
    error = ErrorRed,
    onError = ErrorOnRed,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer
)

private val DarkScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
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
    outline = DarkOutline,
    error = DarkErrorRed,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

@Composable
fun TimeTraceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    visualStyle: VisualStyle = VisualStyle.MATERIAL3,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scheme = when {
        // Material You / 莫奈取色 is Android 12+ only.
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        darkTheme -> DarkScheme
        else -> LightScheme
    }

    CompositionLocalProvider(
        LocalVisualStyle provides visualStyle,
        LocalBaseColorScheme provides scheme
    ) {
        // The shape of this composition must NOT depend on the style.
        //
        // This used to be an if/else that wrapped `content` in a Box for GLASS and not
        // for MATERIAL3. Switching tiers therefore moved `content` to a different
        // position in the tree, which discarded every `remember` inside it — including
        // rememberNavController() in the app shell — so changing 视觉风格 silently threw
        // the user back to the memo list and emptied the back stack.
        //
        // Only the modifier and the colour scheme vary now; the tree stays put.
        val glass = visualStyle == VisualStyle.GLASS
        val backdrop = if (glass) Modifier.background(glassBackdrop(scheme)) else Modifier
        Box(modifier = Modifier.fillMaxSize().then(backdrop)) {
            MaterialTheme(
                colorScheme = if (glass) glassSurfaces(scheme) else scheme,
                content = content
            )
        }
    }
}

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

/**
 * Surface colour for a panel. The glass tier lightens the surface instead of using a
 * real backdrop blur: that keeps frame times flat on mid and low tier devices, which
 * is what 低功耗原则 asks for.
 */
@Composable
fun panelColor(elevated: Boolean = false): Color {
    val scheme = MaterialTheme.colorScheme
    return when (LocalVisualStyle.current) {
        VisualStyle.GLASS ->
            if (elevated) scheme.surfaceVariant.copy(alpha = 0.38f) else scheme.surface.copy(alpha = 0.55f)

        VisualStyle.MATERIAL3 ->
            if (elevated) scheme.surfaceVariant.copy(alpha = 0.55f) else scheme.surface
    }
}

/** Opaque background, safe to fade content into. Never the see-through glass role. */
@Composable
fun scrimColor(): Color = LocalBaseColorScheme.current?.background ?: MaterialTheme.colorScheme.background

/** Hairline that sells the glass tier; nothing at all under Material 3. */
@Composable
fun panelBorderColor(): Color =
    if (LocalVisualStyle.current == VisualStyle.GLASS) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    } else {
        Color.Transparent
    }
