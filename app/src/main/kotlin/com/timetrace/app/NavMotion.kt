package com.timetrace.app

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import com.timetrace.core.ui.theme.Motion
import com.timetrace.core.ui.theme.MotionDurations
import com.timetrace.core.ui.theme.MotionEasing

/**
 * How a page arrives and leaves, in one place.
 *
 * There are two kinds of move in this app and they are deliberately not the same move:
 *
 * - **Between tabs** the pages are peers, so they travel together like one strip: the page
 *   arriving starts a sixth of a screen away on the side it comes from, and both slide the
 *   same direction. A sixth, not a full page, and that is a cost decision as much as a taste
 *   one — every frame of a slide moves a whole screen, and under 毛玻璃 / 液态玻璃 each screen
 *   carries its own full-size recording plus its blur passes, so the displacement is the
 *   expensive part. It also reads better: a small shift says "same app, next page", while a
 *   full-width push says "a new screen opened", which is what the *second* kind of move is for.
 * - **Into a page** (editor, search, settings) is a change of level: the arriving page comes
 *   from further out and the page underneath only leans back — it is being covered, not
 *   replaced. Backwards mirrors both.
 *
 * Incoming motion decelerates, outgoing motion accelerates; using one curve for both is what
 * makes a hand-rolled transition look like two separate slides rather than one movement.
 *
 * Everything here is built from the session's [Motion], so 减少动效 (and the system's
 * 移除动画) collapses the lot to an instant swap without a second code path.
 */
private const val TAB_SHIFT = 6

/** A pushed page arrives from a quarter of the screen away — further, because it is deeper. */
private const val DETAIL_SHIFT = 4

/**
 * +1 when the move goes forward through the tab order, -1 when it goes back, and 0 when it is
 * not a move between two tabs — which is every pushed page, and also a tab re-selected.
 *
 * Tab navigation goes through `popUpTo(notes)` with `restoreState`, so moving back to a tab
 * you have already visited arrives as a *pop*; that is why the pop transitions run the same
 * direction logic rather than a separate one. Route strings are compared by index rather than
 * by "initial == target", so a jump from the first tab to the last still knows it went right.
 */
internal fun tabStep(from: String?, to: String?): Int {
    val fromIndex = Routes.tabs.indexOf(from)
    val toIndex = Routes.tabs.indexOf(to)
    return when {
        fromIndex < 0 || toIndex < 0 || fromIndex == toIndex -> 0
        toIndex > fromIndex -> 1
        else -> -1
    }
}

/**
 * Arriving from `width / shift`: positive starts on the right and slides left into place,
 * negative starts on the left. The fade keeps a slide of a sixth of a screen from looking
 * like a nudge.
 */
private fun enterFrom(motion: Motion, shift: Int): EnterTransition =
    slideInHorizontally(
        animationSpec = motion.tween(MotionDurations.SCREEN, MotionEasing.Decelerate),
        initialOffsetX = { width -> width / shift }
    ) + fadeIn(motion.tween(MotionDurations.SCREEN, MotionEasing.Decelerate))

/**
 * Leaving towards `width / shift`; the signs are the mirror of [enterFrom]'s.
 *
 * The fade is deliberately half the slide. With the two fades matched, the outgoing page is
 * still half opaque when the arriving one is half opaque, and because the shift is only a
 * sixth of a screen the two titles land almost on top of each other — measured in slow motion
 * (10x), 待办 and 专注 printed over one another for the middle of the move. Letting the old
 * page go first is the same trick Material's fade-through uses: the arrival is never sharing
 * the screen with a legible version of what it replaced.
 */
private fun exitTo(motion: Motion, shift: Int): ExitTransition =
    slideOutHorizontally(
        animationSpec = motion.tween(MotionDurations.SCREEN, MotionEasing.Accelerate),
        targetOffsetX = { width -> width / shift }
    ) + fadeOut(motion.tween(MotionDurations.FAST, MotionEasing.Accelerate))

private fun tabEnter(motion: Motion, step: Int): EnterTransition = enterFrom(motion, step * TAB_SHIFT)

private fun tabExit(motion: Motion, step: Int): ExitTransition = exitTo(motion, -step * TAB_SHIFT)

/** A page opening on top of another. */
internal fun navEnter(motion: Motion): EnterTransition = enterFrom(motion, DETAIL_SHIFT)

internal fun navExit(motion: Motion): ExitTransition = androidx.compose.animation.scaleOut(motion.tween(MotionDurations.SCREEN, MotionEasing.Accelerate), targetScale = .97f) +
    fadeOut(motion.tween(MotionDurations.SCREEN, MotionEasing.Accelerate), targetAlpha = .88f)

/** Going back: the page that was covering leaves the way it came, the one below returns. */
internal fun navPopEnter(motion: Motion): EnterTransition = androidx.compose.animation.scaleIn(motion.tween(MotionDurations.SCREEN, MotionEasing.Decelerate), initialScale = .97f) +
    fadeIn(motion.tween(MotionDurations.SCREEN, MotionEasing.Decelerate), initialAlpha = .88f)

internal fun navPopExit(motion: Motion): ExitTransition = exitTo(motion, DETAIL_SHIFT)

/** The one place the two kinds of move are told apart, for all four NavHost slots. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.step(): Int =
    tabStep(initialState.destination.route, targetState.destination.route)

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.transitionEnter(motion: Motion) =
    step().let { if (it != 0) tabEnter(motion, it) else navEnter(motion) }

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.transitionExit(motion: Motion) =
    step().let { if (it != 0) tabExit(motion, it) else navExit(motion) }

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.transitionPopEnter(motion: Motion) =
    step().let { if (it != 0) tabEnter(motion, it) else navPopEnter(motion) }

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.transitionPopExit(motion: Motion) =
    step().let { if (it != 0) tabExit(motion, it) else navPopExit(motion) }
