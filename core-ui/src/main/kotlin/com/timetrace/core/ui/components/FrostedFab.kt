package com.timetrace.core.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.theme.FrostedFill
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.ReportGlassFabTranslation
import com.timetrace.core.ui.theme.LocalVisualCapabilities
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.theme.chromeHighlight
import com.timetrace.core.ui.theme.fabBlurRadius
import com.timetrace.core.ui.theme.fabTint
import com.timetrace.core.ui.theme.panelBorderColor

/**
 * The floating action button, frosted when the tier blurs.
 *
 * The caller must hand in a [BackdropState] that records the content this button floats
 * over — with [com.timetrace.core.ui.theme.tierPaper] painted in so the recording is
 * opaque. Two reasons it cannot reuse the shell's recording: a layer cannot be sampled
 * while it is being recorded (and this button lives inside that one), and the recording
 * would contain the button itself.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun FrostedFab(
    state: BackdropState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 56.dp,
    onTouch: (Boolean) -> Unit = {},
    content: @Composable () -> Unit
) {
    val radius = fabBlurRadius()
    val shape = FloatingActionButtonDefaults.shape
    val frosted = radius != null
    // 液态玻璃 needs the API-33 lens/highlight path. The recording it samples is forced on
    // by the screens that own the backdrop, so every visual tier can feed it; on older
    // devices the button keeps the tier's normal frost.
    val liquid = (
        LocalLiquidGlassFab.current || LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS
    ) && LocalVisualCapabilities.current.liquidGlass
    // Both branches draw their own surface; letting Material's opaque container sit on top
    // would hide the glass entirely on a tier without a blur radius of its own.
    if (liquid) {
        LiquidFab(state, onClick, modifier, diameter, onTouch, content)
        return
    }
    val selfDrawn = frosted
    var originInRoot by remember { mutableStateOf(Offset.Zero) }
    val motion = LocalMotion.current
    val haptics = LocalHapticFeedback.current
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val settleX by animateFloatAsState(if (dragging) dragX else 0f, motion.spring(), label = "fabDragX")
    val settleY by animateFloatAsState(if (dragging) dragY else 0f, motion.spring(), label = "fabDragY")

    // The button arrives rather than appearing.
    //
    // This is the only thing on a page that floats free of it, so it is given a longer,
    // slower settle than the page it sits on: the page's own move is 240ms and this is a
    // soft spring, which reads as "the button came to rest after the page did" instead of as
    // one rigid sheet sliding in. The travel is deliberately generous — 56dp sideways on top
    // of whatever the page itself is doing — because a small nudge on a small element is
    // exactly what reads as rushed.
    var arrived by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { arrived = true }
    val arrival by animateFloatAsState(
        targetValue = if (arrived) 1f else 0f,
        animationSpec = motion.spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "fabArrival"
    )

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { dragging = true; haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                    onDragEnd = { dragging = false; dragX = 0f; dragY = 0f },
                    onDragCancel = { dragging = false; dragX = 0f; dragY = 0f }
                ) { change, amount ->
                    change.consume()
                    dragX = (dragX + amount.x).coerceIn(-48f, 48f)
                    dragY = (dragY + amount.y).coerceIn(-48f, 48f)
                }
            }
            .graphicsLayer {
                // Fading a backdrop-sampling surface as one offscreen layer exposes its
                // rectangular render target against transparency (black on some GPUs).
                // Keep the glass surface fully opaque and animate its arrival geometrically.
                val scale = 0.72f + 0.28f * arrival
                scaleX = scale
                scaleY = scale
                translationX = (1f - arrival) * 56.dp.toPx() + settleX
                translationY = settleY
                rotationZ = settleX / 48f * 4f
                if (dragging) { scaleX = scale * 0.96f; scaleY = scale * 0.96f }
            }
            .clip(shape)
            .border(1.dp, panelBorderColor(), shape)
            .onGloballyPositioned { originInRoot = it.positionInRoot() }
    ) {
        if (radius != null) {
            FrostedFill(
                state = state,
                panelOriginInRoot = originInRoot,
                blurRadius = radius,
                scrim = SolidColor(fabTint()),
                highlight = chromeHighlight()
            )
        }
        FloatingActionButton(
            onClick = onClick,
            shape = shape,
            containerColor = if (selfDrawn) Color.Transparent else FloatingActionButtonDefaults.containerColor,
            // The default shadow is a filled, blurred rounded rect. With a transparent
            // container it stops being a shadow and becomes a grey blob visible straight
            // through the button, which is exactly what a frosted FAB must not have.
            elevation = if (selfDrawn) {
                FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
            } else {
                FloatingActionButtonDefaults.elevation()
            },
            contentColor = if (selfDrawn) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
            content = content
        )
    }
}

@Composable
private fun LiquidFab(
    backdrop: BackdropState,
    onClick: () -> Unit,
    modifier: Modifier,
    diameter: Dp,
    onTouch: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    val motion = LocalMotion.current
    val click by rememberUpdatedState(onClick)
    val touch by rememberUpdatedState(onTouch)
    var held by remember { mutableStateOf(false) }
    var crossedDragSlop by remember { mutableStateOf(false) }
    var displacement by remember { mutableStateOf(Offset.Zero) }
    val press by animateFloatAsState(if (held && !motion.reduced) 1f else 0f, motion.glassScale(held), label = "fabPress")
    val dx by animateFloatAsState(if (motion.reduced) 0f else displacement.x, motion.glassScale(held), label = "fabX")
    val dy by animateFloatAsState(if (motion.reduced) 0f else displacement.y, motion.glassScale(held), label = "fabY")
    val physicalDirection = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1f else -1f
    ReportGlassFabTranslation(if (crossedDragSlop) dx * physicalDirection else 0f)
    val shift = Modifier.offset { IntOffset(dx.roundToInt(), dy.roundToInt()) }
    val density = LocalDensity.current
    val stretchX = with(density) { (abs(dx) * 0.35f).toDp() }
    val stretchY = with(density) { (abs(dy) * 0.35f).toDp() }

    Box(
        modifier.size(diameter).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                down.consume()
                crossedDragSlop = false
                held = true
                touch(true)
                var tapped = false
                try {
                    var change = down
                    while (true) {
                        val delta = change.position - down.position
                        if (!crossedDragSlop && delta.getDistance() > viewConfiguration.touchSlop) {
                            crossedDragSlop = true
                        }
                        val limit = 7.dp.toPx()
                        displacement = Offset((delta.x * 0.24f).coerceIn(-limit, limit), (delta.y * 0.24f).coerceIn(-limit, limit))
                        if (!change.pressed) {
                            tapped = !crossedDragSlop && change.position.x in 0f..size.width.toFloat() &&
                                change.position.y in 0f..size.height.toFloat()
                            break
                        }
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed || event.changes.any { it.id != down.id && it.pressed }) break
                        change.consume()
                    }
                } finally {
                    held = false
                    displacement = Offset.Zero
                    touch(false)
                }
                if (tapped) click()
            }
        }.clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassFabSurface(
            state = backdrop,
            fabShape = CircleShape,
            modifier = Modifier.matchParentSize().then(shift).wrapContentSize(unbounded = true)
                .requiredSize(
                    diameter + (7f * press).dp + stretchX,
                    diameter + (7f * press).dp + stretchY
                ),
            press = press
        )
        Box(shift) {
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                content()
            }
        }
    }
}
