package com.timetrace.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.theme.KyantGlassRole
import com.timetrace.core.ui.theme.KyantGlassSurface

/**
 * Whether the floating action button should use Kyant0/AndroidLiquidGlass, provided once by
 * the app shell from 设置 · 样式. The button still checks the API-33 capability itself and
 * keeps the ordinary frost elsewhere.
 */
val LocalLiquidGlassFab = staticCompositionLocalOf { false }

/** The library-backed face of a liquid-glass FAB. */
@Composable
internal fun LiquidGlassFabSurface(
    state: BackdropState,
    fabShape: Shape,
    modifier: Modifier = Modifier,
    press: Float
) {
    KyantGlassSurface(
        state = state,
        shape = fabShape,
        role = KyantGlassRole.FLOATING_BUTTON,
        modifier = modifier,
        press = press,
        showFixedEdgeLight = true
    )
}
