package com.timetrace.core.ui.components

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.LocalMotion

class TabChrome {
    var compact by mutableStateOf(false)
        private set
    var returnToTop: Int by mutableStateOf(0)
        private set
    var immersive = false
    var enabled = false
    var fab by mutableStateOf<TabFab?>(null)
    var messages by mutableStateOf<SnackbarHostState?>(null)
    private var distance = 0f

    fun scrollBy(consumedDp: Float) {
        if (!enabled || kotlin.math.abs(consumedDp) < 0.25f) return
        val directed = if (compact) consumedDp else -consumedDp
        distance = (distance + directed).coerceAtLeast(0f)
        val next = compactAfterScroll(compact, immersive, distance)
        if (compact != next) {
            distance = 0f
            compact = next
        }
    }

    fun reachedTop() {
        compact = false
        distance = 0f
    }

    fun scrollToTop() {
        reachedTop()
        returnToTop++
    }
}

internal fun compactAfterScroll(compact: Boolean, immersive: Boolean, distance: Float): Boolean =
    if (compact) immersive || distance < 32f else distance >= 64f

class TabFab(val label: String, val action: () -> Unit)

val LocalTabChrome = staticCompositionLocalOf<TabChrome?> { null }
val LocalShellFab = staticCompositionLocalOf { false }
val LocalShellFabClearance = staticCompositionLocalOf { 0.dp }

/** Attach to the actual vertical scroller. The connection only observes consumed user deltas. */
@Composable
fun tabScroll(
    atTop: () -> Boolean,
    scrollToTop: suspend (animate: Boolean) -> Unit
): Modifier {
    val chrome = LocalTabChrome.current ?: return Modifier
    val density = LocalDensity.current.density
    val reduced by rememberUpdatedState(LocalMotion.current.reduced)
    val latestAtTop by rememberUpdatedState(atTop)
    val latestScroll by rememberUpdatedState(scrollToTop)
    LaunchedEffect(chrome) {
        snapshotFlow { latestAtTop() }.collect { if (it) chrome.reachedTop() }
    }
    LaunchedEffect(chrome) {
        var previous = chrome.returnToTop
        snapshotFlow { chrome.returnToTop }.collect {
            if (it != previous) {
                previous = it
                latestScroll(!reduced)
            }
        }
    }
    val connection = remember(chrome, density) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && !latestAtTop()) chrome.scrollBy(consumed.y / density)
                return Offset.Zero
            }
        }
    }
    return Modifier.nestedScroll(connection)
}

@Composable
fun RegisterTabFab(label: String, visible: Boolean = true, action: () -> Unit) {
    val tab = LocalTabChrome.current
    val currentAction by rememberUpdatedState(action)
    DisposableEffect(tab, label, visible) {
        val fab = if (visible) TabFab(label) { currentAction() } else null
        tab?.fab = fab
        onDispose { if (tab?.fab === fab) tab?.fab = null }
    }
}
