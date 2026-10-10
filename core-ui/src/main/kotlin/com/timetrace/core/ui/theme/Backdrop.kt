package com.timetrace.core.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.graphics.ImageBitmap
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

    /** Whether [layer] has ever been recorded. [backdropSource]'s frozen mode needs to know. */
    internal var recorded = false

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
private fun rampMask(lightestAt: ChromeEdge, fromEdgeFraction: Float): Brush {
    val fraction = fromEdgeFraction.coerceIn(0.01f, 1f)
    val stops = when {
        // The whole panel is the ramp: the original behaviour, kept stop for stop.
        fraction >= 0.99f -> RAMP_CURVE
        // Otherwise the curve is compressed into the strip nearest the light edge and then
        // held at 1 for the rest of the panel — one extra stop, and the flat part costs
        // nothing because it is a constant in a gradient.
        else -> buildList {
            addAll(RAMP_CURVE.map { (position, alpha) -> position * fraction to alpha })
            add(1f to 1f)
        }
    }
    val anchored = when (lightestAt) {
        ChromeEdge.TOP -> stops
        // Mirrored: the fade has to start at the far edge and finish at position 0.
        ChromeEdge.BOTTOM -> stops.reversed().map { (position, alpha) -> (1f - position) to alpha }
    }
    return Brush.verticalGradient(
        colorStops = anchored.map { (position, alpha) -> position to Color.Black.copy(alpha = alpha) }
            .toTypedArray()
    )
}

/**
 * How much of the sample survives at each depth of the dissolve band, from the edge the content
 * arrives through (1) to the far edge of the band (0).
 *
 * Deliberately falling away faster than a straight line: the point of the band is that content
 * dissolves as it enters, and a linear fade keeps half the sample alive at the middle of it,
 * which reads as a smear rather than as glass. By the middle it is already below half.
 */
private val DISSOLVE_CURVE = listOf(
    0.00f to 1.00f,
    0.22f to 0.78f,
    0.50f to 0.42f,
    0.78f to 0.13f,
    1.00f to 0.00f
)

/** [DISSOLVE_CURVE] as a DstIn mask, anchored at the edge the content arrives through. */
private fun dissolveMask(lightestAt: ChromeEdge): Brush {
    val stops = when (lightestAt) {
        ChromeEdge.TOP -> DISSOLVE_CURVE
        // Mirrored, exactly as [rampMask] mirrors: the curve's far end has to land on the edge
        // the content does *not* come from.
        ChromeEdge.BOTTOM -> DISSOLVE_CURVE.reversed().map { (position, alpha) -> (1f - position) to alpha }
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
    val lightestAt: ChromeEdge,
    /**
     * How much of the panel, measured from [lightestAt], the gradient gets. Beyond it the
     * heavy blur is flat. 1f spends the whole panel on the ramp; the top bar asks for less,
     * so its gradient is confined to the strip a card actually crosses and the title area
     * above it is uniformly deep.
     */
    val fromEdgeFraction: Float = 1f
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
 *
 * [frozen] stops the recording where it is, so a panel sampling it goes on sampling the same
 * content however the content moves. That is not a look, it is a *diagnostic* (HANDOFF 39.14),
 * and it is the only way to ask its question without a device that reproduces the flicker:
 *
 * - if a frozen panel is perfectly still while the list scrolls, then the movement came from
 *   re-deriving the sample every frame, and a hand-rolled blur has something to fix;
 * - if a frozen panel still moves, then nothing is being re-derived and the movement is the
 *   compositor's — in which case a blur made of our own draws (which composites the same way)
 *   is unlikely to help, and the effort is better spent elsewhere.
 *
 * The first frame is recorded regardless, because switching it on with an empty layer would
 * show a flat bar, which reads as broken rather than as frozen.
 */
fun Modifier.backdropSource(state: BackdropState, frozen: Boolean = false): Modifier = this
    .onGloballyPositioned { state.originInRoot = it.positionInRoot() }
    .drawWithContent {
        if (frozen && state.recorded) {
            drawContent()
            return@drawWithContent
        }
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
        state.recorded = true
        drawContent()
    }

/**
 * A recording that is only made when someone asks for one.
 *
 * [backdropSource] records on every draw, which is right for a surface that is sampled every
 * frame and wrong for a picture that is wanted exactly once: the recording is a full-screen
 * offscreen pass, so an app-wide one that nobody reads would be paid for by every screen of
 * the app on every frame. This records only between [capture] arming it and the answer coming
 * back, and costs one boolean read per frame the rest of the time.
 *
 * The one consumer is the theme peel (`MainActivity`), which needs the outgoing screen as a
 * picture in order to wipe it away.
 */
class SnapshotState internal constructor(internal val layer: GraphicsLayer) {

    /** Read in the draw phase, so arming it from a coroutine invalidates exactly one draw. */
    internal var armed by mutableStateOf(false)

    /** Written in the draw phase: "the node did draw while armed". */
    internal var recorded = false
}

@Composable
fun rememberSnapshotState(): SnapshotState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { SnapshotState(layer) }
}

/**
 * Records what this node draws into [state], but only while a [SnapshotState.capture] waits.
 *
 * Same canvas rebinding trick as [backdropSource], same reason: `drawContent()` follows
 * `drawContext.canvas`, which still points at the screen while this block runs, so without the
 * rebinding the content is painted a second time and the layer stays empty.
 */
fun Modifier.snapshotSource(state: SnapshotState): Modifier = this
    .drawWithContent {
        if (state.armed) {
            val context = drawContext
            val screen = context.canvas
            state.layer.record(
                size = IntSize(size.width.toInt(), size.height.toInt()),
                density = this,
                layoutDirection = this.layoutDirection
            ) {
                val layerCanvas = this.drawContext.canvas
                context.canvas = layerCanvas
                try {
                    this@drawWithContent.drawContent()
                } finally {
                    context.canvas = screen
                }
            }
            state.recorded = true
        }
        drawContent()
    }

/**
 * The outgoing screen as a picture, or null if the node never drew while armed.
 *
 * The wait is a poll rather than a fixed frame count, and that is the whole subtlety. Arming the
 * node is a state write from a coroutine, and whether the frame callback that resumes that
 * coroutine runs before or after the frame's draw is not something a caller can know — so "arm,
 * spend two frames, ask" is a race that fails open (no picture, so the caller switches with no
 * animation) at a rate that depends on which side of the draw the resumption landed. Measured:
 * with the two-frame version the peel ran for the 简约 tier and silently did not for 毛玻璃,
 * one tap apart. Polling until the node reports having drawn costs a frame when it is quick and
 * gives up after [maxFrames] when it is not: a picture that is not there cannot be peeled.
 *
 * A null return is not an error: it means there is no picture to peel, and the caller switches
 * with no animation at all, which is the honest answer.
 */
suspend fun SnapshotState.capture(maxFrames: Int = 4): ImageBitmap? {
    armed = true
    recorded = false
    var waited = 0
    while (!recorded && waited < maxFrames) {
        withFrameNanos { }
        waited++
    }
    armed = false
    if (!recorded || layer.size.width <= 0) return null
    return layer.toImageBitmap()
}

/**
 * The frosted panel behind chrome, as a sibling that fills its parent.
 *
 * [Modifier.tierPaper] has to be painted inside the recorded node: the recording must be
 * opaque, otherwise the live pixels scrolling underneath — which are sharp — blend with it
 * and win, and no amount of blur makes any difference. Given an opaque recording, [scrim]
 * is free to be as light as the tier likes: it is there for legibility, not to hide
 * anything.
 *
 * When [heavyBlurRadius] is set the panel is drawn twice — once at [blurRadius] over the
 * whole panel, once at the heavier radius masked to the strip nearest [ramp]'s light edge.
 * That is the gradient: a card crossing the edge is smeared by the light radius and then
 * deepens into the heavy one, instead of being cut from "sharp" to "flat blur".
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
    ramp: ChromeRamp? = null,
    /** The far end of the gradient. Null with a [ramp] means the panel is flat. */
    heavyBlurRadius: Dp? = null,
    /**
     * Diagnostic: the sample is not being re-recorded (see [backdropSource]), so make the band
     * show nothing *but* the sample. Without this the band mixes the frozen sample with the live
     * content underneath it — which is what the dissolve is for — and the mix is far harder to
     * read than a still image. Opaque and stale is the point: anything still moving in there is
     * the compositor's, not ours.
     */
    frozen: Boolean = false,
) {
    val graded = ramp != null && heavyBlurRadius != null

    if (graded) {
        val band = ramp!!
        val fraction = band.fromEdgeFraction.coerceIn(0.02f, 1f)
        val rest = 1f - fraction
        // The band is measured against the *panel*, and that distinction is the whole reason
        // this is a Column of weighted children rather than one `fillMaxHeight(fraction)`.
        // `fillMaxHeight` resolves against the incoming constraint, which for a bar inside a
        // full-screen parent is the whole screen — so the band came out screen-tall and dragged
        // the bar's own height up with it (the bottom bar ended up in the middle of the screen).
        // `matchParentSize` does not feed back into the panel's size, so the panel is still its
        // content's height, and `weight` is resolved against that.
        Column(modifier = Modifier.matchParentSize()) {
            if (band.lightestAt == ChromeEdge.BOTTOM && rest > 0.001f) {
                Spacer(Modifier.fillMaxWidth().weight(rest))
            }
            // The sample lives in this band, at the edge the content arrives through, and
            // nowhere else: the rest of the panel is the scrim over whatever is behind it.
            //
            // That is the 0.7.7 arrangement (HANDOFF 39.13), and it answers two problems at
            // once. The look: a bar that is a flat colour with the list dissolving into its
            // outer edge, instead of one that is frosted all the way across — which is what the
            // 遮罩透明度 slider always implied, since a thin scrim over a frosted sample is a
            // nearly-sharp copy of the list either way. The cost: the sample is band-height
            // instead of panel-height, and the heavy radius is only paid for there.
            //
            // The dissolve is a DstIn over *both* passes: the blur that has deepened by the far
            // end of the band is also the one that has to be gone by then, so the fade cannot
            // live on either pass alone. Offscreen so the mask reaches only this band.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(fraction)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        if (!frozen) {
                            drawRect(brush = dissolveMask(band.lightestAt), blendMode = BlendMode.DstIn)
                        }
                    }
            ) {
                // Both passes are sized to the band, and both masks span the band: the sliders
                // set the radius at the entry edge, the radius at the deep end, and how tall the
                // whole thing is.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        // The blur goes on the *panel*, not on the recording it samples. A
                        // composable's own blur applies to the node's whole output, which is
                        // exactly what the panel is; a render effect set on the recorded layer,
                        // by contrast, is not carried to the pixels by the nested RenderNode that
                        // drawLayer composites.
                        .blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                        .drawWithContent {
                            drawRecorded(state, panelOriginInRoot)
                            drawContent()
                        }
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .blur(heavyBlurRadius!!, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                        // Its own layer: without it the mask would also clear the opaque lighter
                        // pass underneath, and the band would develop a see-through stripe.
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawRecorded(state, panelOriginInRoot)
                            drawRect(
                                brush = rampMask(band.lightestAt, fromEdgeFraction = 1f),
                                blendMode = BlendMode.DstIn
                            )
                            drawContent()
                        }
                )
            }
            if (band.lightestAt == ChromeEdge.TOP && rest > 0.001f) {
                Spacer(Modifier.fillMaxWidth().weight(rest))
            }
        }
    } else {
        // No ramp configured: the sample covers the panel, which is what every tier did before
        // the band existed and what a tier with no heavy radius still wants.
        Box(
            modifier = Modifier
                .matchParentSize()
                .blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                .drawWithContent {
                    drawRecorded(state, panelOriginInRoot)
                    drawContent()
                }
        )
    }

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
