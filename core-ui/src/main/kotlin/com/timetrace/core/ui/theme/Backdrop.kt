package com.timetrace.core.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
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

    /**
     * Blur radius in pixels, or null for none.
     *
     * The effect has to sit on the *recorded layer*. Wrapping the consumer in
     * `Modifier.blur` looks equivalent and does nothing: the recording is drawn with
     * `drawLayer`, a nested RenderNode is composited as its own layer, and the parent's
     * render effect never reaches those pixels. Measured: taking the radius from 34dp to
     * 150dp left the text scrolling under the bar perfectly readable — what looked like
     * frost was only the tint over the sharp recording. A RenderEffect on the layer itself
     * is applied where that layer is composited, and nothing can bypass it there.
     */
    fun setBlurRadius(radiusPx: Float?) {
        layer.renderEffect = radiusPx
            ?.takeIf { it > 0f }
            ?.let { BlurEffect(it, it, TileMode.Clamp) }
    }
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
        // Drawn directly rather than through the layer: the layer is a *sample* for the
        // chrome, and the content on screen must not be affected by the blur that is set
        // on it. Same number of draws, and the app can never end up blurred by accident.
        drawContent()
    }

/**
 * The frosted panel behind chrome, as a sibling that fills its parent.
 *
 * [Modifier.tierPaper] has to be painted inside the recorded node: the recording must be
 * opaque, otherwise the live pixels scrolling underneath — which are sharp — blend with it
 * and win, and no amount of blur makes any difference. Given an opaque recording, [scrim]
 * is free to be as light as the tier likes: it is there for legibility, not to hide
 * anything.
 */
@Composable
fun BoxScope.FrostedFill(
    state: BackdropState,
    panelOriginInRoot: Offset,
    blurRadius: Dp,
    scrim: Brush,
    highlight: Brush? = null,
    /** How far down the panel the specular wash reaches. */
    highlightFraction: Float = 0.45f
) {
    val radiusPx = with(LocalDensity.current) { blurRadius.toPx() }
    SideEffect { state.setBlurRadius(radiusPx) }

    Box(
        modifier = Modifier
            .matchParentSize()
            .drawWithContent {
                drawRecorded(state, panelOriginInRoot)
                drawContent()
            }
    )

    // The scrim and the highlight sit above the sample, unblurred: a gradient that has been
    // blurred is just a softer gradient, and the lip has to stay crisp.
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
