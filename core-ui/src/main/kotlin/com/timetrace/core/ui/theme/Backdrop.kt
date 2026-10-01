package com.timetrace.core.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * The pixels of the app content, kept aside so floating chrome can frost whatever is
 * sliding underneath it.
 *
 * This is the difference between a translucent panel and an actually frosted one: a
 * translucent colour over the background only looks lighter, it never samples what is
 * behind it. Here the content is recorded once per frame and the bar draws that recording
 * back, blurred and aligned with itself.
 *
 * The cost is real — one extra full-screen offscreen pass per frame, plus one blur per
 * consumer — which is why the doc's 低功耗原则 is taken literally: only the chrome blurs,
 * never the list cards, and the whole thing switches off on devices without `RenderEffect`.
 */
class BackdropState internal constructor(internal val layer: GraphicsLayer) {

    /** Where the recorded content starts, so a consumer can align its sampling. */
    internal var originInRoot by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberBackdropState(): BackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { BackdropState(layer) }
}

/**
 * Records what this node draws into [state], then draws it as usual.
 *
 * Put it only on content that actually passes under the chrome: the recording is a
 * full-size offscreen pass, so wrapping a screen with no frosted surface above it buys
 * nothing.
 */
fun Modifier.backdropSource(state: BackdropState): Modifier = this
    .onGloballyPositioned { state.originInRoot = it.positionInRoot() }
    .drawWithContent {
        val layer = state.layer
        layer.record(
            size = IntSize(size.width.toInt(), size.height.toInt()),
            density = this@drawWithContent,
            layoutDirection = this@drawWithContent.layoutDirection
        ) {
            this@drawWithContent.drawContent()
        }
        drawLayer(layer)
    }

/**
 * The frosted panel behind chrome, as a sibling that fills its parent.
 *
 * The blur is applied to *this* node with `Modifier.blur`, which is the same render
 * effect path the rest of the app uses, rather than to the recorded layer: an effect set
 * on the recorded layer drew the content but never reached the platform.
 *
 * That path is a real Gaussian: `Modifier.blur` builds a `BlurEffect`, which becomes
 * `android.graphics.RenderEffect.createBlurEffect` and ends up as Skia's blur image
 * filter (sigma ≈ 0.577 · radius + 0.5). The radius is a dp value converted to pixels,
 * so 34dp is ~89px of Gaussian sigma on a 2.6x screen.
 *
 * Whether this reads as frosted depends entirely on the recording being **opaque** — see
 * `Modifier.tierPaper()`. A translucent recording blends with the live pixels scrolling
 * underneath, and those live pixels are sharp, so no blur radius makes any difference.
 * Given an opaque recording, [scrim] is free to be as light as the tier likes: it is
 * there for legibility, not to hide anything.
 */
@Composable
fun BoxScope.FrostedFill(
    state: BackdropState,
    panelOriginInRoot: Offset,
    blurRadius: Dp,
    scrim: Brush,
    highlight: Brush? = null,
    /** How far down the panel the specular wash reaches. */
    highlightFraction: Float = 0.45f,
    /** Thicken the frost towards the bottom instead of blurring uniformly. */
    rampBlur: Boolean = false
) {
    if (rampBlur) {
        // Three copies of the same recording at rising radii, each masked by a vertical
        // ramp. The ramps sum to one at every height, so the panel stays opaque while the
        // frost deepens downwards. Two extra blur passes over the chrome, no extra
        // recording.
        blurScales.forEachIndexed { index, scale ->
            FrostedBand(state, panelOriginInRoot, blurRadius * scale, BlurRampMasks[index])
        }
    } else {
        FrostedBand(state, panelOriginInRoot, blurRadius, mask = null)
    }

    // The scrim and the highlight sit above every band, unblurred: a gradient that has
    // been blurred is just a softer gradient, and the lip has to stay crisp.
    Box(
        modifier = Modifier
            .matchParentSize()
            .drawWithContent {
                drawRect(scrim)
                if (highlight != null) {
                    drawRect(
                        brush = highlight,
                        size = Size(size.width, size.height * highlightFraction)
                    )
                }
                drawContent()
            }
    )
}

@Composable
private fun BoxScope.FrostedBand(
    state: BackdropState,
    panelOriginInRoot: Offset,
    radius: Dp,
    mask: Brush?
) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .blur(radius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
            .drawWithContent {
                drawRecorded(state, panelOriginInRoot)
                if (mask != null) {
                    // DstIn keeps what the mask keeps: the bands add up to one opaque
                    // panel instead of stacking translucent ones.
                    drawRect(brush = mask, blendMode = BlendMode.DstIn)
                }
                drawContent()
            }
    )
}

/** Samples the recording, aligned so the part under this node lands under this node. */
private fun DrawScope.drawRecorded(state: BackdropState, panelOriginInRoot: Offset) {
    val layer = state.layer
    if (layer.size.width <= 0) return
    val offset = state.originInRoot - panelOriginInRoot
    clipRect {
        translate(offset.x, offset.y) { drawLayer(layer) }
    }
}

/**
 * The ramp only *deepens* the blur: even the topmost band is more than half the full
 * radius, so the whole bar reads as a Gaussian blur of what is behind it rather than as a
 * translucent panel that happens to be soft near the top edge.
 */
private val blurScales = listOf(0.55f, 0.78f, 1f)

/**
 * Alpha masks for the three bands: 1→0 over the top half, a triangle peaking in the
 * middle, and 0→1 over the bottom half. They sum to exactly one at every height.
 */
private val BlurRampMasks: List<Brush> = listOf(
    Brush.verticalGradient(0f to Color.White, 0.5f to Color.Transparent),
    Brush.verticalGradient(0f to Color.Transparent, 0.5f to Color.White, 1f to Color.Transparent),
    Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color.White)
)

/**
 * Hairline along the top edge of a frosted panel: the glass lip. Drawn over the parent's
 * content so it stays crisp while everything under it is blurred. Null draws nothing —
 * the 毛玻璃 tier asks for no lip at all.
 */
fun Modifier.glassLip(color: Color?): Modifier = drawWithContent {
    drawContent()
    if (color != null) {
        drawLine(
            color = color,
            start = Offset(0f, 0.5f),
            end = Offset(size.width, 0.5f),
            strokeWidth = 1.dp.toPx()
        )
    }
}
