package com.timetrace.core.ui.theme

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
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
import kotlin.math.log2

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
     * Diagnostic: the sample is not being re-recorded (see [backdropSource]), so show nothing
     * *but* the sample — drop the masks that let the live content through. The ramps exist to
     * blend the sample into what is scrolling underneath, which is precisely what makes a
     * frozen panel hard to read; unmasked, the whole panel becomes one still image, and
     * anything still moving in it is the compositor's rather than ours. Stale and opaque is the
     * point. HANDOFF 39.14 has the argument.
     */
    frozen: Boolean = false,
) {
    val graded = ramp != null && heavyBlurRadius != null

    // The layers the pyramid records through, one per halving, remembered unconditionally so
    // that flipping the diagnostic on and off cannot change the shape of this composition (a
    // `remember` inside a branch is discarded and re-created whenever the branch flips).
    //
    // One layer *per pass* rather than two layers ping-ponged, and that is not a matter of
    // taste. Reusing two is a render-node cycle: after `p1 ← sample`, `p2 ← p1`, recording
    // `p1 ← p2` leaves p2 still referencing p1, so HWUI's prepareTree recurses
    // p1 → p2 → p1 → … until the stack dies (512 frames, `SIGSEGV (SEGV_ACCERR)` on the
    // RenderThread). Measured; it is the same failure mode as HANDOFF 40.3's lesson 1.
    // Strictly increasing targets cannot cycle.
    val p1 = rememberGraphicsLayer()
    val p2 = rememberGraphicsLayer()
    val p3 = rememberGraphicsLayer()
    val p4 = rememberGraphicsLayer()
    val pyramid = remember(p1, p2, p3, p4) { listOf(p1, p2, p3, p4) }

    /**
     * Which way this panel blurs.
     *
     * The platform path is `Modifier.blur`, i.e. `RenderEffect` — a real Gaussian, and the one
     * to use unless it misbehaves. [downsampledFrost] swaps in a blur made of our own draws,
     * which is the experiment described in HANDOFF 40.4: the flicker survived every parameter,
     * both renderers and the sample history, so the remaining suspect is the platform blur
     * path itself, and this is the one implementation that does not ask it for a Gaussian.
     */
    val downsample = downsampledFrost()

    // The pyramid only softens anything if each layer is rasterised at its own size; see
    // [forceRaster]. Done once per composition rather than per frame: it is a property of the
    // layer, not of the frame.
    if (downsample && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        SideEffect { pyramid.forEach { it.forceRaster() } }
    }

    // The light pass, and — when graded — the mask that holds the heavy pass to the strip
    // nearest the light edge. Offscreen either way: the mask must reach only the sample
    // drawn inside this layer, or it would punch a see-through band in the list itself.
    Box(
        modifier = Modifier
            .matchParentSize()
            // The blur goes on the *panel*, not on the recording it samples.
            //
            // The blur goes on the panel rather than on the layer behind it. A composable's
            // own blur applies to the node's whole output, which is exactly what the panel
            // is; a render effect set on the recorded layer, by contrast, is not carried to
            // the pixels by the nested RenderNode that drawLayer composites.
            .then(
                if (downsample) {
                    Modifier
                } else {
                    Modifier.blur(blurRadius, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                }
            )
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
                val mask = ramp.takeIf { !frozen }
                when {
                    downsample ->
                        drawPyramidSample(state, panelOriginInRoot, blurRadius.toPx(), pyramid, mask)

                    ramp == null || frozen -> drawRecorded(state, panelOriginInRoot)
                    else -> drawRamped(state, panelOriginInRoot, ramp)
                }
                drawContent()
            }
    )

    // The heavy pass: its own offscreen layer, its own blur, and the same mask. Drawn on
    // top of the light pass so the two genuine radii blend where the mask climbs.
    if (graded) {
        val gradedRamp = ramp!!
        val heavy = heavyBlurRadius!!
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (downsample) {
                        Modifier
                    } else {
                        Modifier.blur(heavy, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                    }
                )
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    if (downsample) {
                        drawPyramidSample(
                            state, panelOriginInRoot, heavy.toPx(), pyramid,
                            gradedRamp.takeIf { !frozen }
                        )
                    } else {
                        clipRect { drawRecorded(state, panelOriginInRoot) }
                        if (!frozen) {
                            drawRect(
                                brush = rampMask(gradedRamp.lightestAt, gradedRamp.fromEdgeFraction),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    }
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
 * The ramp: the light blur painted across the whole panel, then the heavy one laid over it
 * with a mask whose alpha climbs from the emerging edge inwards and then stays at 1.
 *
 * Two draws rather than one, because the point of the gradient is to blend *between two
 * radii*: strip i shows `(1-a)·light + a·heavy`. The light pass underneath is opaque across
 * the full panel, so the panel as a whole stays opaque and the live pixels below never get
 * a vote — which is why a plain alpha-blended pair of blurred images is not used here (it
 * leaves a ghost of the sharp content in the seam).
 *
 * The heavy pass goes through an offscreen layer so the mask reaches only its own pixels:
 * without that, `DstIn` would also clear the opaque light pass underneath it, and the panel
 * would develop a see-through band exactly where the gradient is.
 */
private fun DrawScope.drawRamped(
    state: BackdropState,
    panelOriginInRoot: Offset,
    ramp: ChromeRamp
) {
    val layer = state.layer
    if (layer.size.width <= 0) return
    val offset = state.originInRoot - panelOriginInRoot
    // The light end, the full panel, opaque.
    clipRect { translate(offset.x, offset.y) { drawLayer(layer) } }
    // The heavy end, faded in from the edge the content arrives through.
    drawRect(
        brush = rampMask(ramp.lightestAt, ramp.fromEdgeFraction),
        blendMode = BlendMode.DstIn
    )
}

/**
 * The sample, blurred by halving it over a few passes and drawing the smallest one back up.
 *
 * This is the alternative to asking the platform for a Gaussian (`Modifier.blur`), and it exists
 * for one reason: to be able to tell, on the device that flickers, whether the flicker belongs
 * to the blur or to the compositing underneath it. HANDOFF 40.4 has the argument; the short
 * version is that every parameter, both renderers and the sample's history have been ruled out,
 * which leaves the platform blur path, and this is an implementation that does not ask for a
 * Gaussian.
 *
 * [layers] are handed in rather than created here because creating them needs the composition,
 * and they must be distinct: each pass records into the next layer while drawing the previous
 * one, so a single pair reused would make the two reference each other and HWUI would recurse
 * until the stack dies. See the note at the call site.
 */
private fun DrawScope.drawPyramidSample(
    state: BackdropState,
    panelOriginInRoot: Offset,
    radiusPx: Float,
    layers: List<GraphicsLayer>,
    ramp: ChromeRamp?
) {
    val sample = state.layer
    if (sample.size.width <= 0 || size.width < 4f || size.height < 4f) return
    val offset = state.originInRoot - panelOriginInRoot

    val passes = pyramidPasses(radiusPx, size.width, size.height)
    if (passes <= 0) {
        // Nothing to blur: the live sample, aligned and clipped, is the honest answer.
        clipRect { translate(offset.x, offset.y) { drawLayer(sample) } }
        if (ramp != null) {
            drawRect(
                brush = rampMask(ramp.lightestAt, ramp.fromEdgeFraction),
                blendMode = BlendMode.DstIn
            )
        }
        return
    }

    var carrying: GraphicsLayer = sample
    var width = size.width.toInt()
    var height = size.height.toInt()
    for (pass in 0 until passes) {
        width = (width / 2).coerceAtLeast(1)
        height = (height / 2).coerceAtLeast(1)
        val from = carrying
        val into = layers[pass]
        val first = pass == 0
        into.record(
            size = IntSize(width, height),
            density = this,
            layoutDirection = this.layoutDirection
        ) {
            // Scaling about the origin, not the centre: the layer's (0,0) has to stay the
            // panel's (0,0), or every pass drifts by a fraction of the panel's size.
            scale(0.5f, 0.5f, pivot = Offset.Zero) {
                if (first) {
                    // Only the first pass needs the sample's own offset; after that the
                    // previous layer is already aligned with the panel.
                    translate(offset.x, offset.y) { drawLayer(from) }
                } else {
                    drawLayer(from)
                }
            }
        }
        carrying = into
    }

    val restore = (1 shl passes).toFloat()
    clipRect {
        scale(restore, restore, pivot = Offset.Zero) { drawLayer(carrying) }
    }
    if (ramp != null) {
        drawRect(
            brush = rampMask(ramp.lightestAt, ramp.fromEdgeFraction),
            blendMode = BlendMode.DstIn
        )
    }
}

/**
 * How many halvings a radius asks for.
 *
 * Each halving roughly doubles the blur's standard deviation, so aiming at "sigma ≈ radius"
 * means "passes ≈ log2(radius)". Three clamps keep it honest: [MAX_PYRAMID_PASSES] (which is
 * how many layers the panel remembers), the panel's own size — a working layer below a few
 * pixels on its short side is not a blur, it is a colour field — and a floor of zero, which
 * means "draw the sample as it is".
 */
private fun pyramidPasses(radiusPx: Float, width: Float, height: Float): Int {
    if (radiusPx <= 1f) return 0
    val wanted = (log2(radiusPx.toDouble()) + 0.5).toInt()
    val room = minOf(
        log2((width / 4f).toDouble()).toInt(),
        log2((height / 4f).toDouble()).toInt()
    )
    return wanted.coerceAtMost(room).coerceIn(0, MAX_PYRAMID_PASSES)
}

/** How many layers the panel remembers; also the deepest pyramid it can build. */
private const val MAX_PYRAMID_PASSES = 4

/**
 * The smallest Gaussian that still makes a layer rasterise at *its own* size.
 *
 * Without this the pyramid is not a blur at all, and that is measured rather than assumed: a
 * RenderNode holds a display list, and drawing one scaled makes HWUI **replay** it with the new
 * matrix — text and vectors come out re-rendered, crisp, at the larger size. Screenshots of the
 * pure-draw version put the list behind the bar at very nearly full legibility while the
 * `RenderEffect` version washed it out completely. So the downscaling only becomes a filter once
 * each step is forced through an offscreen raster, and a render effect is the only handle the
 * platform gives for that.
 *
 * One pixel, because that is the smallest radius that is still an effect: the pyramid's halvings
 * supply the rest of the blur, and this pass contributes `2^passes` px after the final upscale.
 * Which is the whole argument for this path — the Gaussian is a small one at a small size
 * instead of a large one across the bar. Whether that is what stops the flicker is the question
 * only the device that flickers can answer (HANDOFF 40.4).
 */
@RequiresApi(Build.VERSION_CODES.S)
private fun GraphicsLayer.forceRaster() {
    renderEffect = BlurEffect(RASTER_SIGMA_PX, RASTER_SIGMA_PX, TileMode.Clamp)
}

/** The forced raster's radius, in the layer's own pixels. */
private const val RASTER_SIGMA_PX = 1f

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
