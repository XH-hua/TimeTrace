package com.timetrace.core.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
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
    modifier: Modifier = Modifier,
    press: Float = 0f,
    showFixedEdgeLight: Boolean = false
) {
    val strength = press.coerceIn(0f, 1f)
    val experiments = LocalGlassExperiments.current
    val backdrop = rememberRecordedBackdrop(state)
    val bottomMaterial = LocalBottomGlassMaterial.current
    val material = when (role) {
        KyantGlassRole.CHROME -> bottomMaterial.capsule
        KyantGlassRole.TOP_CHROME -> null
        KyantGlassRole.SELECTED_TAB -> bottomMaterial.selection
        KyantGlassRole.FLOATING_BUTTON -> bottomMaterial.fab
    }
    val tint = if (role == KyantGlassRole.SELECTED_TAB) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surface
    val surface = tint.copy(alpha = material?.alpha(strength) ?: 0.40f)
    val blurRadius = material?.blur ?: 8.dp
    val bottomEdge = MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
    val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.35f
    val shadowSpec = if (darkSurface && (role == KyantGlassRole.CHROME || role == KyantGlassRole.FLOATING_BUTTON)) {
        Shadow(radius = 20.dp, offset = DpOffset(0.dp, 4.dp), color = Color.Black.copy(alpha = 0.16f))
    } else Shadow.Default

    Box(
        modifier = modifier.trackGlassContact(role).drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                val zoom = if (experiments.magnification && role == KyantGlassRole.SELECTED_TAB) {
                    centerMagnification(strength)
                } else 1f
                val customDispersion = role != KyantGlassRole.TOP_CHROME && experiments.dispersion
                val colorOffsetPx = if (customDispersion) glassChannelOffset(role).dp.toPx() else 0f
                when (role) {
                    KyantGlassRole.CHROME -> {
                        vibrancy()
                        blur(blurRadius.toPx())
                        val height = 16.dp.toPx()
                        val amount = (8f + 5f * strength).dp.toPx()
                        if (customDispersion && Build.VERSION.SDK_INT >= 33) {
                            experimentalCapsuleLens(height, amount, colorOffsetPx, 16.dp.toPx(), zoom)
                        } else lens(height, amount, chromaticAberration = !showFixedEdgeLight)
                    }

                    KyantGlassRole.TOP_CHROME -> {
                        vibrancy()
                        blur(blurRadius.toPx())
                        lens(
                            refractionHeight = 24.dp.toPx(),
                            refractionAmount = 24.dp.toPx()
                        )
                    }

                    KyantGlassRole.SELECTED_TAB -> {
                        vibrancy()
                        blur(blurRadius.toPx())
                        val height = (10f + 3f * strength).dp.toPx()
                        val amount = (14f + 9f * strength).dp.toPx()
                        if (customDispersion && Build.VERSION.SDK_INT >= 33) {
                            experimentalCapsuleLens(height, amount, colorOffsetPx, 10.dp.toPx(), zoom)
                        } else {
                            lens(height, amount)
                            if (zoom > 1f && Build.VERSION.SDK_INT >= 33) experimentalCenterZoom(zoom)
                        }
                    }

                    KyantGlassRole.FLOATING_BUTTON -> {
                        vibrancy()
                        blur(blurRadius.toPx())
                        val height = (12f + 3f * strength).dp.toPx()
                        val amount = (24f + 8f * strength).dp.toPx()
                        if (customDispersion && Build.VERSION.SDK_INT >= 33) {
                            experimentalCapsuleLens(height, amount, colorOffsetPx, 12.dp.toPx(), zoom)
                        } else lens(height, amount)
                    }
                }
            },
            highlight = null,
            shadow = if (role == KyantGlassRole.TOP_CHROME) {
                null
            } else {
                { shadowSpec }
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
            } else if (showFixedEdgeLight) {
                {
                    val maxRadius = size.minDimension / 2f
                    val radius = ((shape as? CornerBasedShape)?.topStart?.toPx(size, this) ?: maxRadius)
                        .coerceIn(0f, maxRadius)
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(radius * 0.42f, radius * 0.18f),
                            radius = (radius * 0.72f).coerceAtLeast(1f)
                        ),
                        cornerRadius = CornerRadius(radius),
                        style = Stroke(width = 1.1.dp.toPx())
                    )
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
