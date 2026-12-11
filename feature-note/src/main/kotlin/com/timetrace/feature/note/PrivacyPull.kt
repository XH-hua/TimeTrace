package com.timetrace.feature.note

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.timetrace.core.data.sync.SyncStatus
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.Motion
import kotlin.math.abs
import kotlin.math.min

/** Height of the sync shelf once the pull-down has opened it. */
internal val SyncShelfHeight = 40.dp

/** Extra travel past the shelf before 隐私备忘录 is armed. */
internal val PrivacyStretchHeight = 120.dp

/** Share of [PrivacyStretchHeight] at which letting go opens the privacy page. */
private const val ARM_FRACTION = 0.8f

/**
 * The list's rubber band, plus the pull-down sync shelf and 隐私备忘录 trigger.
 *
 * One scalar drives two phases so the gesture reads as a single movement:
 *
 * 1. `shelfOffset` grows 0 → [SyncShelfHeight]: the "N 项未同步" shelf expands out of the
 *    top edge and pushes the first card down.
 * 2. `stretchOffset` grows beyond that: the whole list is translated down (up at the
 *    bottom) like a rubber band, revealing the lock hint. Releasing past the arm point
 *    opens 隐私备忘录; releasing earlier springs everything back.
 *
 * The shelf is *persistent*, not a peek: it stays open after the finger leaves and folds
 * only when the user drags upwards again, which is the behaviour the MIUI screenshots
 * suggested. Scrolling up spends its first deltas on folding the shelf (and any remaining
 * stretch) before the list itself is allowed to move.
 */
@Stable
class PrivacyPull internal constructor(
    /** 0 when sync is not configured, which makes the pull go straight to the privacy hint. */
    val shelfMaxPx: Float,
    private val stretchMaxPx: Float,
    private val armedAtPx: Float,
    private val atTop: () -> Boolean,
    private val atBottom: () -> Boolean,
    private val onTrigger: () -> Unit,
    private val haptics: HapticFeedback,
    private val motion: Motion
) {
    /** How far the sync shelf is open, in pixels. */
    var shelfOffset by mutableFloatStateOf(0f)
        private set

    /** List translation, in pixels: positive pulls the top down, negative the bottom up. */
    var stretchOffset by mutableFloatStateOf(0f)
        private set

    /** True once releasing would open 隐私备忘录. */
    val armed: Boolean get() = stretchOffset >= armedAtPx

    private var armAnnounced = false

    /**
     * How much of a finger delta turns into translation. 1:1 right at the edge and heavier
     * the further the band is already stretched, so the list never runs away from the hand.
     */
    private fun resistance(current: Float): Float {
        val share = (abs(current) / stretchMaxPx).coerceIn(0f, 1f)
        return 1f - 0.55f * share
    }

    val connection: NestedScrollConnection = object : NestedScrollConnection {

        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero

            // Dragging back towards the list folds whatever the pull opened before the
            // list is allowed to scroll. This is what makes 上滑 collapse the shelf.
            if (available.y > 0f) {
                if (stretchOffset < 0f) {
                    val take = min(available.y, -stretchOffset)
                    stretchOffset += take
                    return Offset(0f, take)
                }
                return Offset.Zero
            }
            if (available.y < 0f) {
                if (stretchOffset > 0f) {
                    val take = min(-available.y, stretchOffset)
                    stretchOffset -= take
                    if (stretchOffset < armedAtPx) armAnnounced = false
                    return Offset(0f, -take)
                }
                if (shelfOffset > 0f) {
                    val take = min(-available.y, shelfOffset)
                    shelfOffset -= take
                    return Offset(0f, -take)
                }
            }
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero

            if (available.y > 0f) {
                // The list could not use a downward delta: the finger is pulling the top
                // edge. Open the shelf first, then the rubber band.
                if (!atTop()) return Offset.Zero
                var rest = available.y
                if (shelfMaxPx > 0f && shelfOffset < shelfMaxPx) {
                    val add = min(rest, shelfMaxPx - shelfOffset)
                    shelfOffset += add
                    rest -= add
                }
                if (rest > 0f) {
                    stretchOffset = (stretchOffset + rest * resistance(stretchOffset))
                        .coerceAtMost(stretchMaxPx)
                    announceArm()
                }
                return Offset(0f, available.y)
            }

            if (available.y < 0f) {
                // Leftover upwards delta: the bottom edge. A list shorter than the
                // viewport is also "at the bottom", but translating it up would simply
                // drag its only card under the chrome and hide it, so the band is only
                // offered once there is something to scroll away from.
                if (!atBottom() || atTop()) return Offset.Zero
                stretchOffset = (stretchOffset + available.y * resistance(stretchOffset))
                    .coerceAtLeast(-stretchMaxPx)
                return Offset(0f, available.y)
            }
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (shelfOffset == 0f && stretchOffset == 0f) return Velocity.Zero
            // The finger is gone. There is no distance for a fling to travel, so swallow
            // the velocity rather than let the list run while the band springs back.
            return available
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            if (shelfOffset == 0f && stretchOffset == 0f) return Velocity.Zero
            settle()
            return Velocity.Zero
        }
    }

    private fun announceArm() {
        if (armed && !armAnnounced) {
            armAnnounced = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    private suspend fun settle() {
        if (armed) {
            // 松开进入: the release is the confirmation, so fire before animating away.
            shelfOffset = 0f
            stretchOffset = 0f
            armAnnounced = false
            onTrigger()
            return
        }

        val startShelf = shelfOffset
        val startStretch = stretchOffset
        // An almost-open shelf finishes opening; a barely-open one folds away. Leaving it
        // at a fractional height would read as a layout bug.
        val targetShelf = if (startShelf >= shelfMaxPx * 0.5f) shelfMaxPx else 0f
        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = motion.spring<Float>(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMedium
            )
        ) { fraction, _ ->
            shelfOffset = startShelf + (targetShelf - startShelf) * fraction
            stretchOffset = startStretch * (1f - fraction)
        }
        shelfOffset = targetShelf
        stretchOffset = 0f
    }
}

/**
 * Remembers one [PrivacyPull] and keeps its callbacks fresh without rebuilding the state:
 * rebuilding would drop a pull that is already in progress when the list re-composes
 * (which it does on every count change).
 */
@Composable
internal fun rememberPrivacyPull(
    enabled: Boolean,
    atTop: () -> Boolean,
    atBottom: () -> Boolean,
    onTrigger: () -> Unit
): PrivacyPull {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val motion = LocalMotion.current
    val currentAtTop by rememberUpdatedState(atTop)
    val currentAtBottom by rememberUpdatedState(atBottom)
    val currentOnTrigger by rememberUpdatedState(onTrigger)

    val shelfMaxPx = if (enabled) with(density) { SyncShelfHeight.toPx() } else 0f
    val stretchMaxPx = with(density) { PrivacyStretchHeight.toPx() }

    return remember(shelfMaxPx, stretchMaxPx, haptics, motion) {
        PrivacyPull(
            shelfMaxPx = shelfMaxPx,
            stretchMaxPx = stretchMaxPx,
            armedAtPx = stretchMaxPx * ARM_FRACTION,
            atTop = { currentAtTop() },
            atBottom = { currentAtBottom() },
            onTrigger = { currentOnTrigger() },
            haptics = haptics,
            motion = motion
        )
    }
}

/**
 * The sync shelf: red "N 项未同步" when the cloud is behind, a quiet "全部已同步" otherwise.
 *
 * [fraction] is how open the shelf is (0..1); it fades the row while the height is still
 * growing, so text never appears squeezed into a two-pixel slot.
 */
@Composable
internal fun SyncShelfBanner(
    status: SyncStatus,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val unsynced = status.unsynced
    val text = if (unsynced > 0) "$unsynced 项未同步" else "全部已同步"
    val color = if (unsynced > 0) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }
    val icon = if (unsynced > 0) Icons.Filled.CloudUpload else Icons.Filled.CloudDone

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = color.copy(alpha = color.alpha * fraction.coerceIn(0f, 1f)),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = fraction.coerceIn(0f, 1f) * 0.85f
            ),
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * The lock hint that appears in the gap the rubber band opens. Wording flips at the arm
 * point so the release is never a surprise.
 */
@Composable
internal fun PrivacyPullHint(
    stretchPx: Float,
    armed: Boolean,
    modifier: Modifier = Modifier
) {
    if (stretchPx <= 0f) return
    val density = LocalDensity.current
    val progress = (stretchPx / with(density) { PrivacyStretchHeight.toPx() })
        .coerceIn(0f, 1f)

    Column(
        modifier = modifier.alpha(progress),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (armed) "松开进入隐私备忘录" else "继续下拉进入隐私备忘录",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
