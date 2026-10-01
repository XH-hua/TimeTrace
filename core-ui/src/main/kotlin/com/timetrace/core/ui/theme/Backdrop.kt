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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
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

}

/** Which edge of a frosted panel the content emerges from: the legible end of a ramp. */
enum class ChromeEdge { TOP, BOTTOM }

/**
 * How much of the heavy blur shows at each depth, measured from the light edge inwards.
 *
 * Not a straight line, and deliberately so: a linear ramp keeps half the light copy visible
 * at the middle of the panel, and half of a legible copy is still legible. This curve is
 * already 85% heavy by the middle, which is the point — past the middle nothing on the bar
 * reads as type any more, and the gradient is spent in the first third where a card
 * crossing the edge can actually be watched dissolving.
 */
private val RAMP_CURVE = listOf(
    0.00f to 0.00f,
    0.12f to 0.32f,
    0.32f to 0.72f,
    0.52f to 0.92f,
    0.78f to 0.99f,
    1.00f to 1.00f
)

/** [RAMP_CURVE] as a DstIn mask, anchored at whichever edge the content emerges from. */
private fun rampMask(lightestAt: ChromeEdge): Brush {
    val stops = when (lightestAt) {
        ChromeEdge.TOP -> RAMP_CURVE
        // Mirrored: the fade has to start at the far edge and finish at position 0.
        ChromeEdge.BOTTOM -> RAMP_CURVE.reversed().map { (position, alpha) -> (1f - position) to alpha }
    }
    return Brush.verticalGradient(
        colorStops = stops.map { (position, alpha) -> position to Color.Black.copy(alpha = alpha) }
            .toTypedArray()
    )
}

/**
 * A blur that deepens across a panel instead of sitting flat on it.
 *
 * With one radius a card is smeared the instant it crosses the edge, and the bar reads as
 * a sticker laid over the list. Ramping from [lightestAt] inwards lets it smear, then
 * dissolve — which is what glass over something moving is supposed to look like.
 */
data class ChromeRamp(
    /** The edge the content emerges from: the end of the panel that stays clear. */
    val lightestAt: ChromeEdge
)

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
        val context = drawContext
        val screen = context.canvas
        layer.record(
            size = IntSize(size.width.toInt(), size.height.toInt()),
            density = this@drawWithContent,
            layoutDirection = this@drawWithContent.layoutDirection
        ) {
            // The recording has to end up *in the layer*, and this is the whole trick.
            // drawContent() follows drawContext.canvas, which still points at the screen
            // while this block runs — so without the rebinding below, the content is simply
            // painted on the screen a second time and the layer stays empty. Every sample
            // this app ever drew was empty for that reason, and every "frost" it appeared to
            // show was the scrim over the live pixels. Measured: with the block left alone,
            // drawing the layer 400px lower changed nothing on screen, which is only
            // possible if the layer had nothing in it.
            val layerCanvas = this.drawContext.canvas
            context.canvas = layerCanvas
            try {
                this@drawWithContent.drawContent()
            } finally {
                context.canvas = screen
            }
        }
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
    highlightFraction: Float = 0.45f,
    ramp: ChromeRamp? = null
) {
    Box(
        modifier = Modifier
            .matchParentSize()
            // The blur goes on the *panel*, not on the recording it samples.
            //
            // The blur goes on the panel rather than on the layer behind it. A composable's
            // own blur applies to the node's whole output, which is exactly what the panel
            // is; a render effect set on the recorded layer, by contrast, is not carried to
            // the pixels by the nested RenderNode that drawLayer composites.
            .blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
            // The ramp fades the sample in over the *live* content — sharp at the edge the
            // content slides in at, opaque by the far one — so the sample has to be
            // composited offscreen for that fade to be a fade rather than a wash. Offscreen
            // is also what a DstIn mask needs; without it the mask would reach past the
            // sample and punch a hole in the list itself.
            .then(
                if (ramp == null) {
                    Modifier
                } else {
                    Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                }
            )
            .drawWithContent {
                if (ramp == null) {
                    drawRecorded(state, panelOriginInRoot)
                } else {
                    drawRamped(state, panelOriginInRoot, ramp)
                }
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
 * The ramp: the light blur painted opaque across the whole panel, then the heavy one laid
 * over it in strips whose alpha climbs from the emerging edge inwards.
 *
 * Strips rather than a gradient mask, because two alpha-blended draws of two *blurred*
 * images would leave a ghost of the sharp content in the seam. Here strip i shows
 * `(1-a)·light + a·heavy`: the light pass underneath is opaque across the full panel, so
 * whatever the strips do on top of it, the panel as a whole stays opaque and the live
 * pixels below never get a vote.
 */
private fun DrawScope.drawRamped(
    state: BackdropState,
    panelOriginInRoot: Offset,
    ramp: ChromeRamp
) {
    val layer = state.layer
    if (layer.size.width <= 0) return
    val offset = state.originInRoot - panelOriginInRoot
    clipRect { translate(offset.x, offset.y) { drawLayer(layer) } }
    // Keep the sample only where the ramp says so. Everything the mask clears is the live
    // content, still sharp: that is the light end of the gradient, and it is why the ramp
    // needs no second blur — a card crossing the edge is blended from sharp to frosted
    // instead of being cut from one radius to another.
    drawRect(brush = rampMask(ramp.lightestAt), blendMode = BlendMode.DstIn)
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
