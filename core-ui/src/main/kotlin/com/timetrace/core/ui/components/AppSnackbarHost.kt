package com.timetrace.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.LocalBottomBarInset

data class AppMessage(
    override val message: String,
    val isError: Boolean = false,
    override val actionLabel: String? = null,
    override val duration: SnackbarDuration =
        if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Long,
    override val withDismissAction: Boolean = false
) : SnackbarVisuals

@Composable
fun AppSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    val tab = LocalTabChrome.current
    if (tab != null) {
        // The shell renders this beside its backdrop recording so messages stay sharp.
        DisposableEffect(tab, hostState) {
            tab.messages = hostState
            onDispose { if (tab.messages === hostState) tab.messages = null }
        }
    } else {
        val safeBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        AppMessageOverlay(hostState, maxOf(LocalBottomBarInset.current, safeBottom), modifier = modifier)
    }
}

@Composable
fun AppMessageOverlay(
    hostState: SnackbarHostState,
    bottomInset: Dp,
    fabTop: Dp = 0.dp,
    fabEndSpan: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxWidth().padding(bottom = bottomInset + 10.dp), contentAlignment = Alignment.Center) {
        SnackbarHost(
            hostState = hostState,
            modifier = Modifier.layout { measurable, constraints ->
                val message = measurable.measure(constraints.copy(maxWidth = (constraints.maxWidth - 32.dp.roundToPx()).coerceAtLeast(0)))
                val overlapsFab = (constraints.maxWidth - message.width) / 2 < fabEndSpan.roundToPx()
                val lift = if (overlapsFab) (fabTop - bottomInset).roundToPx().coerceAtLeast(0) else 0
                layout(message.width, message.height + lift) { message.place(0, 0) }
            }
        ) { data ->
            val error = (data.visuals as? AppMessage)?.isError == true
            val colors = MaterialTheme.colorScheme
            if (error || data.visuals.actionLabel != null) {
                Snackbar(
                    snackbarData = data,
                    actionOnNewLine = androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.2f ||
                        (data.visuals.actionLabel?.length ?: 0) > 4,
                    shape = RoundedCornerShape(20.dp),
                    containerColor = if (error) colors.errorContainer else colors.inverseSurface,
                    contentColor = if (error) colors.onErrorContainer else colors.inverseOnSurface,
                    actionColor = if (error) colors.onErrorContainer else colors.inversePrimary
                )
            } else {
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.inverseSurface,
                    contentColor = colors.inverseOnSurface
                ) {
                    Text(
                        data.visuals.message,
                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
