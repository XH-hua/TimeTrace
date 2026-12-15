package com.timetrace.feature.note

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.Motion
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign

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

/** How far above its resting place the lock hint starts, before dropping into it. */
internal val PrivacyPullHintDrop = 28.dp

/**
 * The list's rubber band, the sync drawer and the 隐私备忘录 trigger.
 *
 * One scalar, [rawPull], is the finger's accumulated travel past the edge. Everything
 * visible is derived from it:
 *
 * - the first [SyncStatusRowHeight] of the band opens the sync drawer inside the top
 *   chrome (the row is collapsed to zero height otherwise);
 * - whatever is left translates the list;
 * - releasing after [PrivacyPullArm] of finger travel opens the privacy page.
 *
 * The band is **asymptotic**: `visual = max * raw / (raw + softness)`. It has no hard
 * cap, so a long pull keeps moving the list a little instead of coming to a stop, but
 * each additional dp of finger travel moves the list less than the one before. That is
 * the MIUI-style "it keeps following, but it gets heavy" feel.
 *
 * The drawer is the same two-stage gesture 0.9.4 had: the first stage opens the sync
 * row, the second pulls the list. The difference is where the row lives — this version
 * animates its height *inside* the chrome (above the folder chips) instead of drawing an
 * overlay under the chrome. Swiping up unwinds [rawPull] before the list is allowed to
 * scroll, so the drawer folds first.
 */
@Stable
class PrivacyPull internal constructor(
    /** 0 when sync is not configured, which removes the drawer stage entirely. */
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

    /** The band's visual offset before the drawer is taken out. */
    private val visualOffset: Float
        get() {
            val raw = rawPull
            if (raw == 0f) return 0f
            return sign(raw) * maxVisualPx * abs(raw) / (abs(raw) + softnessPx)
        }

    /** How far the drawer is open, in pixels. Always 0 for a bottom pull. */
    val shelfOffset: Float
        get() = if (rawPull <= 0f) 0f else min(visualOffset, shelfMaxPx)

    /** List translation, in pixels: positive pulls the top down, negative the bottom up. */
    val stretchOffset: Float
        get() = visualOffset - shelfOffset

    /** True once releasing would open 隐私备忘录. */
    val armed: Boolean get() = rawPull >= armTravelPx

    private var armAnnounced = false

    val connection: NestedScrollConnection = object : NestedScrollConnection {

        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero

            // Dragging back towards the list unwinds the band before the list is allowed
            // to scroll. This is what makes 上滑 collapse the drawer first.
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
        // An almost-open drawer finishes opening; a barely-open one folds away. Leaving it
        // at a fractional height would read as a layout bug. The target is expressed in
        // finger travel, so the visible drawer lands exactly on its own height.
        val target = if (start > 0f && shelfMaxPx > 0f && shelfOffset >= shelfMaxPx * 0.5f) {
            rawForShelfFull()
        } else {
            0f
        }
        animate(
            initialValue = start,
            targetValue = target,
            animationSpec = motion.spring<Float>(
                // The drawer opens with a little bounce, but settling back to either
                // edge must not cross zero. In particular, a bottom overscroll returning
                // from a negative value used to overshoot positive and flash the sync
                // drawer open for a frame.
                dampingRatio = 1f,
                stiffness = Spring.StiffnessMedium
            )
        ) { value, _ ->
            rawPull = clampSettleValue(start, target, value)
        }
        rawPull = target
    }

    /**
     * The finger travel at which the band's visual offset equals the drawer's height.
     * Solving `max * r / (r + softness) = shelf` for r.
     */
    private fun rawForShelfFull(): Float {
        if (shelfMaxPx <= 0f || maxVisualPx <= shelfMaxPx) return 0f
        return shelfMaxPx * softnessPx / (maxVisualPx - shelfMaxPx)
    }
}

/** Keeps a spring that settles to zero from crossing the zero line. */
internal fun clampSettleValue(start: Float, target: Float, animated: Float): Float =
    if (target == 0f && start <= 0f) animated.coerceAtMost(0f) else animated

/**
 * Remembers one [PrivacyPull] and keeps its callbacks fresh without rebuilding the state:
 * rebuilding would drop a pull that is already in progress when the list re-composes
 * (which it does on every count change).
 *
 * [enabled] is whether 坚果云 is set up: without an account the drawer stage is removed
 * (its height is zero) and the pull goes straight to the privacy hint.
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

    val shelfMaxPx = if (enabled) with(density) { SyncStatusRowHeight.toPx() } else 0f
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
 * The lock hint that appears once releasing would enter 隐私备忘录.
 *
 * There is only one state, so there is only one sentence: 松手进入隐私备忘录. The earlier
 * "继续下拉" phase is deliberately gone — the hint is the release confirmation, not a
 * progress label.
 *
 * The caller only composes this while [PrivacyPull.armed] is true, so its first
 * composition *is* its entrance: the column starts [PrivacyPullHintDrop] above its
 * resting place and springs down into it, with a little overshoot. Leaving the
 * composition when the pull drops back below the arm point resets the animation, so a
 * second pull plays the drop again.
 */
@Composable
internal fun PrivacyPullHint(
    stretchPx: Float,
    modifier: Modifier = Modifier
) {
    if (stretchPx <= 0f) return

    val density = LocalDensity.current
    val motion = LocalMotion.current
    // Reduced motion starts in place: the animation below then has nothing to travel,
    // and the hint is simply there once the pull is armed.
    val drop = remember { Animatable(if (motion.reduced) 0f else 1f) }
    LaunchedEffect(Unit) {
        drop.animateTo(
            targetValue = 0f,
            animationSpec = motion.spring<Float>(
                // Bouncy on purpose: the request was for the text to *jump* down out of
                // the bar, and a no-bounce settle reads as a slide, not a drop.
                dampingRatio = 0.42f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    val dropPx = with(density) { (PrivacyPullHintDrop * drop.value).toPx() }

    Column(
        modifier = modifier.graphicsLayer { translationY = -dropPx },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "松手进入隐私备忘录",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
