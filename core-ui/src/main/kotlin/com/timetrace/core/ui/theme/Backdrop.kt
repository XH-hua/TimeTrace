package com.timetrace.core.ui.theme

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
import kotlin.math.ceil
import kotlin.math.ln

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
     * Bumped once per drawn frame of the recording.
     *
     * A panel that samples this recording is re-rendered by the compositor whenever the layer
     * changes, but Compose only re-runs a *draw lambda* when something it read was invalidated.
     * A panel that does more than read the layer — one that folds it into an accumulator, say —
     * therefore has to read this to be told that there is a new frame to fold. It is written in
     * the recording's draw block, so it ticks exactly when the content draws and stops with it.
     */
    internal var frameToken by mutableStateOf(0)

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
        state.frameToken++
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
 *
 * [smoothing] folds the sample over time before either pass blurs it. It exists because of a
 * reported flicker that no radius or tint could touch (HANDOFF 39.10): blurring a *new* sample
 * every frame recomputes the blur over content that moved, and on at least one device that
 * lands on a coarse two-dimensional grid whose cells jump as the content crosses them — square
 * blocks flickering in the bar, worse the slower the list is scrolled. Mixing the previous
 * frames in first turns each jump into a fraction of itself; see [SmoothSample].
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
     * How much of the frames before this one the panel keeps, 0..1. 0 blurs exactly this
     * frame's sample, which is what the app shipped with; higher values trade a little lag
     * for stability. Off by default.
     */
    smoothing: Float = 0f,
) {
    val graded = ramp != null && heavyBlurRadius != null
    val smooth = remember(state) { SmoothSample() }
    val smoothingOn = smoothing > 0f
    val thisFrame = (1f - smoothing).coerceIn(0.05f, 1f)
    // Long enough for the blend to actually arrive: the residual after n frames is
    // `smoothing^n`, so a fixed tail would leave a heavy blend frozen part-way. Capped, because
    // this is paid in extra frames drawn after every scroll.
    val settleFrames = remember(smoothing) {
        if (smoothing <= 0f) 0 else ceil(ln(0.02f) / ln(smoothing)).toInt().coerceIn(4, 48)
    }
    val slots = listOf(rememberGraphicsLayer(), rememberGraphicsLayer(), rememberGraphicsLayer())
    val weighted = rememberGraphicsLayer()

    if (smoothingOn) {
        // Filled before the passes read it — a preceding sibling is drawn first — and it draws
        // nothing itself: its whole job is to have the sample ready in `smooth.current`.
        Box(
            modifier = Modifier.matchParentSize().drawWithContent {
                // A new frame of the recording means the content moved. The settle tail keeps
                // folding for a few frames after it stops, so the frost converges on the final
                // position instead of freezing part-way between two of them.
                val token = state.frameToken
                if (token != smooth.lastToken) {
                    smooth.lastToken = token
                    smooth.settle = settleFrames
                } else if (smooth.settle > 0) {
                    smooth.settle--
                    // Read and written in the same lambda: this is "draw one more frame", and
                    // it stops on its own when the tail runs out.
                    smooth.tick += 1
                }
                val previous = if (smooth.frames > 0) slots[(smooth.next + 2) % 3] else null
                val target = slots[smooth.next]
                // The one that was the target two frames ago. Its display list still names the
                // layer we are about to write, so leaving it alone would close a loop — see
                // SmoothSample.
                val stale = slots[(smooth.next + 1) % 3]
                smooth.next = (smooth.next + 1) % 3
                smooth.frames++
                val context = drawContext
                val screen = context.canvas
                val panelSize = IntSize(size.width.toInt(), size.height.toInt())
                // This frame's sample, with its weight baked in as alpha. A layer can be recorded
                // and then drawn in the same frame, and the weight is a `DstIn` against the
                // layer's own pixels — the same trick the ramp uses, and for the same reason: it
                // reaches only what is inside this layer.
                weighted.record(size = panelSize, density = this, layoutDirection = this.layoutDirection) {
                    val layerCanvas = this.drawContext.canvas
                    context.canvas = layerCanvas
                    try {
                        drawRecorded(state, panelOriginInRoot)
                        if (previous != null) {
                            drawRect(
                                color = Color.Black.copy(alpha = thisFrame),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    } finally {
                        context.canvas = screen
                    }
                }
                target.record(size = panelSize, density = this, layoutDirection = this.layoutDirection) {
                    val layerCanvas = this.drawContext.canvas
                    context.canvas = layerCanvas
                    try {
                        // Blur is linear, so folding unblurred samples and then blurring is the
                        // same as blurring each and folding those — and the first is the cheap
                        // one. Nothing blurred is ever fed back in, so the lag cannot show a
                        // ghost of the content; it can only make the frost trail it.
                        if (previous != null && previous.size.width > 0) drawLayer(previous)
                        drawLayer(weighted)
                    } finally {
                        context.canvas = screen
                    }
                }
                // Empty, which is what removes its edges. Cheap: begin and end a recording with
                // nothing in it.
                stale.record(size = panelSize, density = this, layoutDirection = this.layoutDirection) { }
                smooth.current = target
                drawContent()
            }
        )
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
                    drawRecorded(state, panelOriginInRoot, over = smooth.current)
                } else {
                    drawRamped(state, panelOriginInRoot, ramp, over = smooth.current)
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
                .blur(heavy, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    clipRect { drawRecorded(state, panelOriginInRoot, over = smooth.current) }
                    drawRect(
                        brush = rampMask(gradedRamp.lightestAt, gradedRamp.fromEdgeFraction),
                        blendMode = BlendMode.DstIn
                    )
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

/**
 * Samples the recording, aligned so the part under this node lands under this node.
 *
 * [over] replaces the recording with an already-aligned panel-sized layer — the accumulator —
 * in which case there is nothing to translate.
 */
private fun DrawScope.drawRecorded(
    state: BackdropState,
    panelOriginInRoot: Offset,
    over: GraphicsLayer? = null
) {
    val layer = over ?: state.layer
    if (layer.size.width <= 0) return
    val offset = if (over != null) Offset.Zero else state.originInRoot - panelOriginInRoot
    clipRect {
        translate(offset.x, offset.y) { drawLayer(layer) }
    }
}

/**
 * The time-smoothed sample: three panel-sized layers, rotated, holding a running blend of the
 * last few frames of content.
 *
 * **Three, not two, and the old one is emptied every frame — because two layers that draw each
 * other are a cycle in the render node graph.** `drawLayer` inside a `record` makes the drawn
 * layer a *child* of the recording node, so a ping-pong pair leaves A naming B and B naming A,
 * and the compositor walks that loop until the stack runs out: the first version of this file
 * died with `SIGSEGV, likely due to stack overflow` and a 512-deep backtrace of
 * `RenderNode::prepareTreeImpl` alternating with `prepareListAndChildren`. With a third slot the
 * chain is a path (target → source → stale) rather than a loop, and emptying the stale slot —
 * which is what still names the target, from two frames ago — keeps it that way. That empty
 * record costs one begin/end with no ops in it.
 *
 * Without the settle tail the frost freezes part-way between the last two samples — invisible
 * after a slow drag, but a fast fling can leave the last frame thirty pixels from the one before
 * it, and a frozen half-way blend of those would sit there until the next scroll.
 *
 * [current] is the only state here, and the accumulator never reads it — it reads [next] and
 * [frames], which are plain fields. That asymmetry is deliberate: a draw lambda that reads a
 * state it also writes asks Compose for another frame every frame, which on a settled screen
 * would mean the chrome redrawing at 60 Hz forever.
 */
private class SmoothSample {

    /** Read by the passes, written once per accumulated frame. */
    var current by mutableStateOf<GraphicsLayer?>(null)

    /** Which slot the next composite goes into, so slots do not name each other in a loop. */
    var next = 0

    /** The first frame has nothing behind it to fold in. */
    var frames = 0

    var lastToken = -1
    var settle = 0

    /** One more frame, please: read and written by the settle tail, bounded by [settle]. */
    var tick by mutableStateOf(0)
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
    ramp: ChromeRamp,
    over: GraphicsLayer? = null
) {
    // The light end, the full panel, opaque.
    drawRecorded(state, panelOriginInRoot, over = over)
    // The heavy end, faded in from the edge the content arrives through.
    drawRect(
        brush = rampMask(ramp.lightestAt, ramp.fromEdgeFraction),
        blendMode = BlendMode.DstIn
    )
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
