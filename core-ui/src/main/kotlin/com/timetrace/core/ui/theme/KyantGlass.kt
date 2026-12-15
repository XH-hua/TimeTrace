package com.timetrace.core.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

/** The three distinct glass bodies used by Kyant0/AndroidLiquidGlass. */
enum class KyantGlassRole {
    CHROME,
    TOP_CHROME,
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
        KyantGlassRole.CHROME,
        KyantGlassRole.TOP_CHROME -> MaterialTheme.colorScheme.surface.copy(alpha = 0.40f)
        KyantGlassRole.SELECTED_TAB -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        KyantGlassRole.FLOATING_BUTTON -> MaterialTheme.colorScheme.surface.copy(alpha = 0.28f)
    }
    val bottomEdge = MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)

    Box(
        modifier = modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                when (role) {
                    KyantGlassRole.CHROME,
                    KyantGlassRole.TOP_CHROME -> {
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
            // The library's default specular rim outlines every edge. A top chrome
            // touches the top of the window, so that turns into a visible frame around
            // the status bar. The bottom bar keeps the rim; the top bar gets one explicit
            // hairline along its rounded lower edge only.
            highlight = if (role == KyantGlassRole.TOP_CHROME) {
                null
            } else {
                { Highlight.Default }
            },
            shadow = if (role == KyantGlassRole.TOP_CHROME) {
                null
            } else {
                { Shadow.Default }
            },
            onDrawSurface = { drawRect(surface) },
            onDrawFront = if (role == KyantGlassRole.TOP_CHROME) {
                {
                    val cornerPx = 28.dp.toPx()
                    val strokePx = 1.dp.toPx()
                    val half = strokePx / 2f
                    val path = Path().apply {
                        moveTo(half, size.height - cornerPx)
                        arcTo(
                            rect = Rect(half, size.height - cornerPx * 2f + half, cornerPx * 2f - half, size.height - half),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = -90f,
                            forceMoveTo = false
                        )
                        lineTo(size.width - cornerPx, size.height - half)
                        arcTo(
                            rect = Rect(size.width - cornerPx * 2f + half, size.height - cornerPx * 2f + half, size.width - half, size.height - half),
                            startAngleDegrees = 90f,
                            sweepAngleDegrees = -90f,
                            forceMoveTo = false
                        )
                    }
                    drawPath(path, bottomEdge, style = Stroke(width = strokePx))
                }
            } else {
                null
            }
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
