package com.timetrace.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.theme.KyantGlassRole
import com.timetrace.core.ui.theme.KyantGlassSurface
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.MotionDurations
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

data class LiquidGlassBottomBarItem(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit
)

const val LIQUID_GLASS_BOTTOM_BAR_HEIGHT_DP = 64
const val LIQUID_GLASS_BOTTOM_BAR_COMPACT_DP = 52
const val LIQUID_GLASS_BOTTOM_BAR_GAP_DP = 8

internal fun glassTabAt(x: Float, width: Float, count: Int, rtl: Boolean): Int {
    val physical = (x / width * count).toInt().coerceIn(0, count - 1)
    return if (rtl) count - physical - 1 else physical
}

internal fun glassTabDestination(
    target: Int, selected: Int, dragged: Boolean, held: Boolean, outsideDp: Float, cancelled: Boolean
): Int? = target.takeUnless {
    cancelled || outsideDp > 56f || (target == selected && (dragged || held))
}

internal fun glassPressAt(outsideDp: Float): Float = ((56f - outsideDp) / 32f).coerceIn(0f, 1f)

@Composable
fun LiquidGlassBottomBar(
    state: BackdropState,
    items: List<LiquidGlassBottomBarItem>,
    compactProgress: Float,
    onTouch: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptics = LocalHapticFeedback.current
    val motion = LocalMotion.current
    val selectedIndex = items.indexOfFirst { it.selected }.coerceAtLeast(0)
    val count = items.size
    val selectedSlot = if (rtl) count - 1 - selectedIndex else selectedIndex
    val latestItems by rememberUpdatedState(items)
    val latestSelected by rememberUpdatedState(selectedIndex)
    val latestOnTouch by rememberUpdatedState(onTouch)
    var finger by remember { mutableStateOf<Offset?>(null) }
    var dragSlot by remember { mutableFloatStateOf(0f) }
    var intensity by remember { mutableFloatStateOf(0f) }
    var speed by remember { mutableFloatStateOf(0f) }
    var lastMotion by remember { mutableStateOf(0L) }
    var dragging by remember { mutableStateOf(false) }
    val press by animateFloatAsState(
        if (motion.reduced) 0f else intensity, motion.glassScale(intensity > 0f), label = "tabPress"
    )
    LaunchedEffect(lastMotion) {
        delay(MotionDurations.FAST.toLong())
        speed = 0f
    }
    val targetSlot = if (finger != null && intensity > 0f) dragSlot else selectedSlot.toFloat()
    val animatedSlot by animateFloatAsState(
        targetSlot, motion.glassSelection(intensity > 0f, speed), label = "tabCenter"
    )
    val slot = if (dragging && intensity > 0f) targetSlot else animatedSlot
    val stretch by animateFloatAsState(
        if (motion.reduced || finger == null) 0f else speed,
        motion.tween(MotionDurations.FAST), label = "tabStretch"
    )
    val height = (64f - 12f * compactProgress).dp

    BoxWithConstraints(modifier.height(height)) {
        val itemWidth = maxWidth / count
        val touch = finger ?: Offset(0.5f, 0.5f)
        val horizontalShift = ((touch.x - 0.5f) * 8f * press).dp
        val verticalShift = ((touch.y - 0.5f) * 6f * press).dp
        val logicalShift = if (rtl) -horizontalShift else horizontalShift
        KyantGlassSurface(
            state, CircleShape, KyantGlassRole.CHROME,
            Modifier.fillMaxSize().offset(logicalShift, verticalShift)
                .wrapContentSize(unbounded = true)
                .requiredSize(maxWidth + 4.dp * press, height + 6.dp * press),
            press = press,
            showFixedEdgeLight = true
        )

        val baseWidth = (itemWidth - 8.dp) * (1f - compactProgress) +
            minOf(44.dp, itemWidth - 4.dp) * compactProgress
        val baseHeight = height - 8.dp
        val lead = (targetSlot - animatedSlot).coerceIn(-1f, 1f) * if (dragging) 0f else press
        val width = minOf(baseWidth + (8f * press + 12f * stretch + 14f * abs(lead)).dp, itemWidth + 12.dp)
        val outerLimit = if (compactProgress > 0f) 2.dp else 4.dp
        val center = (itemWidth * (slot + 0.5f) + (6f * lead).dp).coerceIn(
            maxOf(0.dp, width / 2 - outerLimit), maxOf(width / 2 - outerLimit, maxWidth - width / 2 + outerLimit)
        )
        val start = if (rtl) maxWidth - center - width / 2 else center - width / 2
        KyantGlassSurface(
            state, CircleShape, KyantGlassRole.SELECTED_TAB,
            Modifier.offset(x = start, y = 4.dp - 5.dp * press)
                .width(width).height(baseHeight + 10.dp * press),
            press = press,
            showFixedEdgeLight = true
        )

        Row(
            modifier = Modifier.fillMaxSize().selectableGroup().pointerInput(count, rtl) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    down.consume()
                    val tracker = VelocityTracker()
                    val stride = size.width.toFloat() / count
                    val original = latestSelected
                    var lastTick = down.uptimeMillis
                    var lastCenter = (down.position.x / stride - 0.5f).roundToInt().coerceIn(0, count - 1)
                    val downSlot = lastCenter
                    var crossedSlop = false
                    var commit: Int? = null
                    var releaseSpeed = 0f
                    latestOnTouch(true)
                    try {
                        var change = down
                        while (true) {
                            val pos = change.position
                            val dx = pos.x - down.position.x
                            crossedSlop = crossedSlop || abs(dx) > viewConfiguration.touchSlop
                            dragging = crossedSlop
                            val outside = maxOf(0f, -pos.y, pos.y - size.height) / density
                            intensity = glassPressAt(outside)
                            finger = Offset((pos.x / size.width).coerceIn(0f, 1f), (pos.y / size.height).coerceIn(0f, 1f))
                            tracker.addPosition(change.uptimeMillis, pos)
                            if (crossedSlop) {
                                val raw = pos.x / stride - 0.5f
                                val bounded = raw.coerceIn(0f, count - 1f)
                                val distance = raw - bounded
                                val snapped = bounded + (bounded.roundToInt() - bounded) *
                                    (1f - abs(bounded - bounded.roundToInt()) * 2f) * 0.32f
                                dragSlot = snapped + (distance * 0.16f).coerceIn(-4.dp.toPx() / stride, 4.dp.toPx() / stride)
                                val tick = bounded.roundToInt()
                                if (tick != lastCenter && intensity > 0f && change.uptimeMillis - lastTick >= MotionDurations.FAST) {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    lastTick = change.uptimeMillis
                                }
                                lastCenter = tick
                                speed = (abs(tracker.calculateVelocity().x) / density / 1800f).coerceIn(0f, 1f)
                                lastMotion = change.uptimeMillis
                                releaseSpeed = speed
                            } else {
                                dragSlot = downSlot.toFloat()
                            }
                            if (!change.pressed) {
                                commit = glassTabDestination(
                                    glassTabAt(pos.x, size.width.toFloat(), count, rtl), original, crossedSlop,
                                    change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis,
                                    outside, cancelled = false
                                )
                                break
                            }
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed || event.changes.any { it.id != down.id && it.pressed }) break
                            change.consume()
                        }
                    } finally {
                        finger = null
                        intensity = 0f
                        dragging = false
                        speed = releaseSpeed
                        latestOnTouch(false)
                    }
                    commit?.let { latestItems[it].onClick() }
                }
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val physical = if (rtl) count - 1 - index else index
                val distance = abs(itemWidth.value * (physical + 0.5f) - center.value)
                val coverage = ((width.value / 2 + 12f - distance) / 24f).coerceIn(0f, 1f)
                val tint = lerp(MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.primary, coverage)
                Column(
                    Modifier.weight(1f).fillMaxHeight()
                        .clickable(indication = null, interactionSource = null, role = Role.Tab, onClick = item.onClick)
                        .semantics { selected = item.selected },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(24.dp))
                    if (compactProgress < 1f) {
                        Box(Modifier.height(16.dp * (1f - compactProgress)), contentAlignment = Alignment.Center) {
                            Text(item.label, Modifier.alpha(1f - compactProgress), color = tint,
                                maxLines = 1, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
