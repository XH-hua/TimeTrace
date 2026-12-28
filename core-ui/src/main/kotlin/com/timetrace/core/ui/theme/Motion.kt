package com.timetrace.core.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.DurationBasedAnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring as springOf
import androidx.compose.animation.core.tween as tweenOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset

/**
 * Every duration and curve the app is allowed to move with.
 *
 * One table rather than a `tween(180)` at each call site: motion that is described in ten
 * places drifts apart within a release or two, and the drift is exactly what makes an app
 * feel assembled instead of designed. The numbers are deliberately small — this is a
 * notebook, and the list scrolling under the finger is the thing that should read as
 * motion, not the chrome above it.
 *
 * The ceiling is [CELEBRATE], and it is spent in exactly one place (a finished pomodoro).
 */
object MotionDurations {
    /** A control answering a tap: a chip, a switch, a row revealing its action. */
    const val FAST = 120

    /** Local content appearing or leaving: a card, an empty state, a progress line. */
    const val BASE = 180

    /** A whole screen arriving or leaving. */
    const val SCREEN = 240

    /**
     * A screen-covering move: the theme changing, drawn as the old screen being wiped away by a
     * circle growing out of the control that was used. Longer than [SCREEN] because the circle
     * has to cross the whole screen and still read as one gesture rather than as a wipe.
     */
    const val REVEAL = 420

    /** The one flourish in the app: a pomodoro round finishing (HANDOFF 34.8). */
    const val CELEBRATE = 400
}

/**
 * The curves, named for what they do rather than for how they are shaped.
 *
 * [Decelerate] and [Accelerate] are a pair: a transition that uses one curve for both halves
 * looks like two separate slides, because whatever is leaving and whatever is arriving move
 * on the same schedule. Giving the arrival the decelerating curve and the departure the
 * accelerating one is what makes it read as a single movement — Material's shared axis does
 * exactly this, and it is the whole reason `SCREEN` transitions need two easings and not one.
 */
object MotionEasing {
    /** The default: a change that starts and ends on screen. */
    val Standard: Easing = FastOutSlowInEasing

    /** Something arriving: quick off the mark, settling into place. */
    val Decelerate: Easing = LinearOutSlowInEasing

    /** Something leaving: unhurried at first, gone by the end. */
    val Accelerate: Easing = FastOutLinearInEasing
}

/**
 * The app's motion, and whether it has been asked to stop.
 *
 * Call sites read a spec from here instead of building one, which is what lets 减少动效 be a
 * single decision: [reduced] collapses *every* spec to `snap()`, so nothing has to remember
 * to check a flag. A screen that is written after this file exists gets the behaviour for
 * free, which is the only version of this that stays true.
 *
 * Two switches feed [reduced], and either one is enough:
 *
 * - the in-app 减少动效 switch (设置 · 外观), because the app's own sliders and switches are
 *   what a user is actually looking at when the motion starts to bother them;
 * - the system's 移除动画 (`ANIMATOR_DURATION_SCALE`, the "Remove animations" accessibility
 *   setting), because someone who turned it on meant it for every app.
 *
 * Worth writing down: Compose's own animations do **not** honour that system setting — they
 * are driven by `withFrameNanos` rather than by `ValueAnimator`, so the platform never gets
 * a chance to scale them. Reading it here is the whole reason this class exists.
 */
class Motion internal constructor(val reduced: Boolean, val systemDisabled: Boolean = false) {
    fun glassSelection(pressed: Boolean, speed: Float): AnimationSpec<Float> =
        if (pressed) spring(dampingRatio = 1f, stiffness = 700f)
        else spring(dampingRatio = 0.88f - speed * 0.20f, stiffness = 410f)

    fun glassLayout(): AnimationSpec<Float> = spring(dampingRatio = 0.80f, stiffness = 390f)

    fun glassScale(active: Boolean): AnimationSpec<Float> =
        if (active) tween(100, MotionEasing.Decelerate)
        else spring(dampingRatio = 0.72f, stiffness = 420f)


    /**
     * A duration-based spec, or `snap()` when motion is off.
     *
     * Generic so one call serves `animateFloatAsState`, `fadeIn`, `animateFloat` and the
     * rest without a cast at the call site.
     */
    fun <T> tween(
        durationMillis: Int,
        easing: Easing = MotionEasing.Standard
    ): DurationBasedAnimationSpec<T> =
        if (reduced) snap() else tweenOf(durationMillis, easing = easing)

    /**
     * A spring, for the one job springs are actually good at: something the finger was
     * touching settling into place (a row sliding into a gap it just opened).
     */
    fun <T> spring(
        dampingRatio: Float = Spring.DampingRatioNoBouncy,
        stiffness: Float = Spring.StiffnessMediumLow
    ): AnimationSpec<T> =
        if (reduced) snap() else springOf(dampingRatio = dampingRatio, stiffness = stiffness)

    /**
     * Placement spec for `Modifier.animateItem`: how the rows around one that vanished
     * close the gap. A spring, because the gap-closing is the continuation of the gesture
     * that caused it; with motion off it becomes `snap` and the list simply re-lays out.
     */
    val itemPlacement: FiniteAnimationSpec<IntOffset>
        get() = if (reduced) {
            snap()
        } else {
            springOf(
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = IntOffset.VisibilityThreshold
            )
        }

    companion object {
        /** Motion on. Shared instance, so the CompositionLocal default allocates nothing. */
        internal val Enabled = Motion(reduced = false)
    }
}

/**
 * The motion in force. Provided once by the app shell; `core-ui` and every feature module
 * read it, so nothing has to reach for a settings snapshot to animate.
 */
val LocalMotion = staticCompositionLocalOf { Motion.Enabled }

/**
 * Whether the system is letting anything animate: 移除动画 in 无障碍 sets the animator
 * duration scale to 0.
 *
 * Read from the provider rather than through `ValueAnimator.areAnimatorsEnabled()`, which
 * answers the same question from a value the framework pushes into the process. Measured on
 * the emulator: with the app running, flipping the scale to 0 was picked up either way, but
 * flipping it back to 1 left `areAnimatorsEnabled()` false until the process restarted, so
 * the app stayed frozen after the setting was turned off again. The provider is the source
 * of truth; the only thing the cached version adds is a test framework's in-process
 * override, which nothing here relies on.
 */
private fun animationsAllowed(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

/**
 * Builds the session's [Motion] from the in-app switch plus the system's animation setting.
 *
 * Reads the system setting through a [ContentObserver] rather than once at startup: it can
 * be flipped in 开发者选项 while the app sits in the background, and coming back to a screen
 * that still animates would look like the switch did nothing.
 */
@Composable
fun rememberMotion(reduceMotion: Boolean): Motion {
    val context = LocalContext.current
    var systemAllows by remember { mutableStateOf(animationsAllowed(context)) }

    DisposableEffect(context) {
        // Main-thread observer: the setting can be flipped while the app is in the
        // background, and a Compose state write has to happen on the main thread. The null
        // callback is the two-argument constructor, which is not the deprecated one.
        val observer = object : ContentObserver(Handler(Looper.getMainLooper(), null)) {
            override fun onChange(selfChange: Boolean) {
                systemAllows = animationsAllowed(context)
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer
        )
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }

    return remember(reduceMotion, systemAllows) {
        if (reduceMotion || !systemAllows) Motion(reduced = true, systemDisabled = !systemAllows) else Motion.Enabled
    }
}
