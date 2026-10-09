package com.timetrace.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.LocalBottomBarInset

/**
 * The snackbar host every page uses, lifted clear of the floating bottom bar.
 *
 * This was a real bug rather than a polish item: the bottom bar belongs to the *app* shell
 * while a page's snackbar belongs to the page's own `Scaffold`, so the bar is painted after
 * it — and on the tiers that blur, the snackbar was inside the bar's recording too. A finished
 * pomodoro therefore announced itself as a blurred ghost *underneath* the navigation bar.
 *
 * Material's own `Scaffold` lifts a snackbar above its `bottomBar` slot, but this bar does not
 * live in the page's Scaffold; it lives one level up. That is the same reason the lists carry
 * [LocalBottomBarInset] themselves — see its comment in core-ui/theme/Theme.kt. This is that
 * arrangement applied to the one remaining piece of chrome a page puts at the bottom.
 */
@Composable
fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        // A little clear of the bar rather than flush against it: the bar's top edge is a
        // gradient that the snackbar would otherwise be read as sitting inside.
        modifier = modifier.padding(bottom = LocalBottomBarInset.current + 8.dp)
    )
}
