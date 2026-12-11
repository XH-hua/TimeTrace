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
import com.timetrace.core.ui.theme.LocalDynamicAccent
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.Motion
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

/** Height of the sync shelf once the pull-down has opened it. */
internal val SyncShelfHeight = 40.dp

/**
 * The rubber band's asymptote. The list approaches it but never reaches it, so the
 * finger can always keep moving — the whole point of the band.
 */
internal val PrivacyPullMax = 240.dp

/**
 * Softness of the band: at this much finger travel the list has moved half of
 * [PrivacyPullMax]. Larger = looser, smaller = tighter.
 */
internal val PrivacyPullSoftness = 170.dp

/**
 * Finger travel (not visual offset) at which releasing opens 隐私备忘录. Measured on the
 * finger rather than on the list because the whole request was for a *longer* gesture:
 * the list only travels about 160dp by the time this is reached.
 */
internal val PrivacyPullArm = 340.dp

/**
 * The list's rubber band, plus the pull-down sync shelf and 隐私备忘录 trigger.
 *
 * One scalar, [rawPull], is the finger's accumulated travel past the edge. Everything
 * visible is derived from it through [rubberBand]:
 *
 * - the shelf is the first [SyncShelfHeight] of the band's visual offset;
 * - the rest is the list's translation;
 * - releasing after [PrivacyPullArm] of finger travel opens the privacy page.
 *
 * The band is **asymptotic**: `visual = max * raw / (raw + softness)`. It has no hard
 * cap, so a long pull keeps moving the list a little instead of coming to a stop, but
 * each additional dp of finger travel moves the list less than the one before. That is
 * the MIUI-style "it keeps following, but it gets heavy" feel.
 */
@Stable
class PrivacyPull internal constructor(
    /** 0 when sync is not configured, which makes the pull go straight to the privacy hint. */
    val shelfMaxPx: Float,
    private val maxVisualPx: Float,
    private val softnessPx: Float,
    private val armTravelPx: Float,
    private val atTop: () -> Boolean,
    private val atBottom: () -> Boolean,
    private val onTrigger: () -> Unit,
    private val haptics: HapticFeedback,
    private val motion: Motion
) {
    /** Finger travel past the top edge (positive) or past the bottom edge (negative). */
    var rawPull by mutableFloatStateOf(0f)
        private set

    /** The band's visual offset: what the list actually moves by. */
    private val visualOffset: Float
        get() {
            val raw = rawPull
            if (raw == 0f) return 0f
            return sign(raw) * maxVisualPx * abs(raw) / (abs(raw) + softnessPx)
        }

    /** How far the shelf is open, in pixels. Always 0 for a bottom pull. */
    val shelfOffset: Float
        get() = if (rawPull <= 0f) 0f else min(visualOffset, shelfMaxPx)

    /** List translation, in pixels: positive pulls the top down, negative the bottom up. */
    val stretchOffset: Float
        get() = visualOffset - shelfOffset

    /** True once releasing would open 隐私备忘录. */
    val armed: Boolean get() = rawPull >= armTravelPx

    /** 0..1 towards the arm point, for the hint's fade. */
    val armProgress: Float
        get() = (rawPull / armTravelPx).coerceIn(0f, 1f)

    /** 0..1 how open the shelf is. */
    val shelfFraction: Float
        get() = if (shelfMaxPx <= 0f) 0f else (shelfOffset / shelfMaxPx).coerceIn(0f, 1f)

    private var armAnnounced = false

    val connection: NestedScrollConnection = object : NestedScrollConnection {

        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero

            // Dragging back towards the list unwinds the band before the list is allowed
            // to scroll. This is what makes 上滑 collapse the shelf.
            if (available.y > 0f) {
                if (rawPull < 0f) {
                    val take = min(available.y, -rawPull)
                    rawPull += take
                    return Offset(0f, take)
                }
                return Offset.Zero
            }
            if (available.y < 0f) {
                if (rawPull > 0f) {
                    val take = min(-available.y, rawPull)
                    rawPull -= take
                    if (!armed) armAnnounced = false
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
                // edge. Accumulate it; the visible movement is derived from it.
                if (!atTop()) return Offset.Zero
                rawPull = (rawPull + available.y).coerceAtMost(maxVisualPx * 50f)
                announceArm()
                return Offset(0f, available.y)
            }

            if (available.y < 0f) {
                // Leftover upwards delta: the bottom edge. A list shorter than the
                // viewport is also "at the bottom", but translating it up would simply
                // drag its only card under the chrome and hide it, so the band is only
                // offered once there is something to scroll away from.
                if (!atBottom() || atTop()) return Offset.Zero
                rawPull = (rawPull + available.y).coerceAtLeast(-maxVisualPx * 50f)
                return Offset(0f, available.y)
            }
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            if (rawPull == 0f) return Velocity.Zero
            // The finger is gone. There is no distance for a fling to travel, so swallow
            // the velocity rather than let the list run while the band springs back.
            return available
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            if (rawPull == 0f) return Velocity.Zero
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
            rawPull = 0f
            armAnnounced = false
            onTrigger()
            return
        }

        val start = rawPull
        // An almost-open shelf finishes opening; a barely-open one folds away. Leaving it
        // at a fractional height would read as a layout bug. The target is expressed in
        // finger travel, so the visible shelf lands exactly on SyncShelfHeight.
        val target = if (start > 0f && shelfOffset >= shelfMaxPx * 0.5f) {
            rawForShelfFull()
        } else {
            0f
        }
        animate(
            initialValue = start,
            targetValue = target,
            animationSpec = motion.spring<Float>(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMedium
            )
        ) { value, _ ->
            rawPull = value
        }
        rawPull = target
    }

    /**
     * The finger travel at which the band's visual offset equals the shelf's height.
     * Solving `max * r / (r + softness) = shelf` for r.
     */
    private fun rawForShelfFull(): Float {
        if (shelfMaxPx <= 0f || maxVisualPx <= shelfMaxPx) return 0f
        return shelfMaxPx * softnessPx / (maxVisualPx - shelfMaxPx)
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
    val maxVisualPx = with(density) { PrivacyPullMax.toPx() }
    val softnessPx = with(density) { PrivacyPullSoftness.toPx() }
    val armTravelPx = with(density) { PrivacyPullArm.toPx() }

    return remember(shelfMaxPx, maxVisualPx, softnessPx, armTravelPx, haptics, motion) {
        PrivacyPull(
            shelfMaxPx = shelfMaxPx,
            maxVisualPx = maxVisualPx,
            softnessPx = softnessPx,
            armTravelPx = armTravelPx,
            atTop = { currentAtTop() },
            atBottom = { currentAtBottom() },
            onTrigger = { currentOnTrigger() },
            haptics = haptics,
            motion = motion
        )
    }
}

/**
 * The sync shelf: "N 项未同步" when the cloud is behind, a quiet "全部已同步" otherwise.
 *
 * When 动态取色 is on, the unsynced line uses the theme's primary (the wallpaper accent)
 * instead of the fixed warning red; the rest of the app still follows the chosen style.
 */
@Composable
internal fun SyncShelfBanner(
    status: SyncStatus,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val unsynced = status.unsynced
    // Null unless 动态取色 is on; the watermark accent is used even on 简约, where the
    // rest of the scheme is deliberately monochrome.
    val dynamicAccent = LocalDynamicAccent.current
    val text = if (unsynced > 0) "$unsynced 项未同步" else "全部已同步"
    val color = when {
        unsynced <= 0 -> MaterialTheme.colorScheme.primary
        dynamicAccent != null -> dynamicAccent
        else -> MaterialTheme.colorScheme.error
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
    progress: Float,
    modifier: Modifier = Modifier
) {
    if (stretchPx <= 0f) return

    Column(
        modifier = modifier.alpha(progress.coerceIn(0f, 1f)),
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
