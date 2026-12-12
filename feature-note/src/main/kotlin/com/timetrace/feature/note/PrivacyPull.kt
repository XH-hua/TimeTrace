package com.timetrace.feature.note

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Velocity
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

/**
 * How far along the way to [PrivacyPullArm] the lock hint starts to appear, in `0..1`.
 *
 * The hint used to fade in from the very first pixel of stretch, which announced the
 * gesture before the user had decided to make it. Halfway is also where the list has
 * moved exactly half of [PrivacyPullMax] (the softness is half the arm travel), so
 * "接近一半" reads the same whether it is measured on the finger or on the list.
 */
internal const val PrivacyPullHintFrom = 0.5f

/** Width of the hint's fade-in, in the same `0..1` units. */
internal const val PrivacyPullHintFade = 0.12f

/** How far above its resting place the hint starts, before dropping into it. */
internal val PrivacyPullHintDrop = 28.dp

/**
 * The list's rubber band and the 隐私备忘录 trigger.
 *
 * One scalar, [rawPull], is the finger's accumulated travel past the edge. The list's
 * translation is derived from it through [rubberBand], and releasing after
 * [PrivacyPullArm] of finger travel opens the privacy page.
 *
 * The band is **asymptotic**: `visual = max * raw / (raw + softness)`. It has no hard
 * cap, so a long pull keeps moving the list a little instead of coming to a stop, but
 * each additional dp of finger travel moves the list less than the one before. That is
 * the MIUI-style "it keeps following, but it gets heavy" feel.
 *
 * There used to be a second stage: the first 40dp of the band opened the "N 项未同步"
 * shelf, and only what was left translated the list. The sync line now lives
 * permanently in the top chrome (see `SyncStatusRow`), so the pull has one job again —
 * the list follows the finger from the first pixel, and the hint simply waits until
 * halfway.
 */
@Stable
class PrivacyPull internal constructor(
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

    /** List translation, in pixels: positive pulls the top down, negative the bottom up. */
    val stretchOffset: Float
        get() = visualOffset

    /** True once releasing would open 隐私备忘录. */
    val armed: Boolean get() = rawPull >= armTravelPx

    /** 0..1 towards the arm point. */
    val armProgress: Float
        get() = (rawPull / armTravelPx).coerceIn(0f, 1f)

    /**
     * 0..1 opacity of the lock hint: zero until [PrivacyPullHintFrom] of the way to the
     * arm point, then a short fade so the hint does not pop into existence. Pulling back
     * below the threshold fades it out again, which is what makes the gesture reversible.
     */
    val hintProgress: Float
        get() = ((armProgress - PrivacyPullHintFrom) / PrivacyPullHintFade).coerceIn(0f, 1f)

    private var armAnnounced = false

    val connection: NestedScrollConnection = object : NestedScrollConnection {

        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput) return Offset.Zero

            // Dragging back towards the list unwinds the band before the list is allowed
            // to scroll.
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

        // There is no shelf to finish opening any more: a released band always closes.
        // The spring is the same one the shelf used, so the pull keeps the exact feel it
        // was tuned for.
        animate(
            initialValue = rawPull,
            targetValue = 0f,
            animationSpec = motion.spring<Float>(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMedium
            )
        ) { value, _ ->
            rawPull = value
        }
        rawPull = 0f
    }
}

/**
 * Remembers one [PrivacyPull] and keeps its callbacks fresh without rebuilding the state:
 * rebuilding would drop a pull that is already in progress when the list re-composes
 * (which it does on every count change).
 */
@Composable
internal fun rememberPrivacyPull(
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

    val maxVisualPx = with(density) { PrivacyPullMax.toPx() }
    val softnessPx = with(density) { PrivacyPullSoftness.toPx() }
    val armTravelPx = with(density) { PrivacyPullArm.toPx() }

    return remember(maxVisualPx, softnessPx, armTravelPx, haptics, motion) {
        PrivacyPull(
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
 * The lock hint that appears in the gap the rubber band opens. Wording flips at the arm
 * point so the release is never a surprise.
 *
 * The hint only exists while [progress] is above zero (see [PrivacyPull.hintProgress]),
 * so its first composition *is* its entrance: the column starts [PrivacyPullHintDrop]
 * above its resting place and springs down into it, with a little overshoot. Returning
 * from the composable when the pull closes is deliberate — it resets the animation, so
 * a second pull plays the drop again instead of restoring a half-faded hint.
 */
@Composable
internal fun PrivacyPullHint(
    stretchPx: Float,
    armed: Boolean,
    progress: Float,
    modifier: Modifier = Modifier
) {
    if (stretchPx <= 0f || progress <= 0f) return

    val density = LocalDensity.current
    val motion = LocalMotion.current
    // Reduced motion starts in place: the animation below then has nothing to travel,
    // and the hint is simply there once the threshold is crossed.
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
        modifier = modifier
            .graphicsLayer { translationY = -dropPx }
            .alpha(progress.coerceIn(0f, 1f)),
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
