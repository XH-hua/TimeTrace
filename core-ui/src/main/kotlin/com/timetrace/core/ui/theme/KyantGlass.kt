package com.timetrace.core.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/** The three distinct glass bodies used by Kyant0/AndroidLiquidGlass. */
enum class KyantGlassRole {
    CHROME,
    SELECTED_TAB,
    FLOATING_BUTTON
}

/**
 * Draws one Kyant0/AndroidLiquidGlass surface over the recording already owned by the
 * screen. Keeping the recording out of this component lets the top chrome, bottom chrome
 * and FAB share one full-size pass instead of asking the library to record the screen again
 * for every piece of glass.
 *
 * The effect values follow the examples shipped with AndroidLiquidGlass 1.0.6. The order is
 * significant: vibrancy gives blur the padding it needs, and lens runs last so it samples
 * the already blurred backdrop.
 */
@Composable
fun KyantGlassSurface(
    state: BackdropState,
    shape: Shape,
    role: KyantGlassRole,
    modifier: Modifier = Modifier
) {
    val backdrop = rememberRecordedBackdrop(state)
    val surface = when (role) {
        KyantGlassRole.CHROME -> MaterialTheme.colorScheme.surface.copy(alpha = 0.40f)
        KyantGlassRole.SELECTED_TAB -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        KyantGlassRole.FLOATING_BUTTON -> MaterialTheme.colorScheme.surface.copy(alpha = 0.28f)
    }

    Box(
        modifier = modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                when (role) {
                    KyantGlassRole.CHROME -> {
                        vibrancy()
                        blur(8.dp.toPx())
                        lens(
                            refractionHeight = 24.dp.toPx(),
                            refractionAmount = 24.dp.toPx()
                        )
                    }

                    KyantGlassRole.SELECTED_TAB -> {
                        vibrancy()
                        blur(4.dp.toPx())
                        lens(
                            refractionHeight = 10.dp.toPx(),
                            refractionAmount = 14.dp.toPx(),
                            chromaticAberration = true
                        )
                    }

                    KyantGlassRole.FLOATING_BUTTON -> {
                        vibrancy()
                        blur(2.dp.toPx())
                        lens(
                            refractionHeight = 12.dp.toPx(),
                            refractionAmount = 24.dp.toPx()
                        )
                    }
                }
            },
            onDrawSurface = { drawRect(surface) }
        )
    )
}

@Composable
internal fun rememberRecordedBackdrop(state: BackdropState): Backdrop =
    remember(state) { RecordedBackdrop(state) }

/**
 * Adapts TimeTrace's existing [BackdropState] recording to the library's [Backdrop].
 *
 * The modifier records the content once in screen coordinates. The glass node asks for its
 * own root coordinates, so subtracting the two origins puts the pixels behind that node
 * under its lens without another full-screen recording.
 */
internal class RecordedBackdrop(
    private val state: BackdropState
) : Backdrop {

    override val isCoordinatesDependent: Boolean = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        val glass = coordinates ?: return
        val offset = glass.positionInRoot() - state.originInRoot
        withTransform({ translate(-offset.x, -offset.y) }) {
            drawLayer(state.layer)
        }
    }
}
