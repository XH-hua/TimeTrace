package com.timetrace.feature.note

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.components.FloatingScaffold
import com.timetrace.core.ui.theme.LocalVisualSpec
import com.timetrace.core.ui.theme.VisualStyle
import com.timetrace.core.ui.theme.backdropSource
import com.timetrace.core.ui.theme.decoratePage
import com.timetrace.core.ui.theme.tierPaper

@Composable
internal fun PrivacyScaffold(
    backdrop: BackdropState,
    unlocked: Boolean,
    topBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit,
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val style = LocalVisualSpec.current.style
    val shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    if (style == VisualStyle.LIQUID_GLASS) {
        FloatingScaffold(topBar, snackbarHost, floatingActionButton,
            existingSource = backdrop, paperOnly = true, content = content)
        return
    }
    Box(Modifier.fillMaxSize()) {
        // The secure content is a sibling of the source. Only theme paper is sampled.
        if (unlocked) Box(Modifier.fillMaxSize().backdropSource(backdrop).tierPaper())
        Scaffold(
            containerColor = if (unlocked) Color.Transparent else colors.background,
            topBar = {
                Box(Modifier.fillMaxWidth()) {
                    if (unlocked) when (style) {
                        VisualStyle.GLASS -> Box(
                            Modifier.matchParentSize().clip(shape).background(
                                Brush.verticalGradient(listOf(colors.surfaceContainerHigh, colors.surfaceContainerLow))
                            )
                        )
                        VisualStyle.MATERIAL3 -> Box(Modifier.matchParentSize().background(colors.surfaceContainerLow))
                        else -> Box(Modifier.matchParentSize().background(colors.background))
                    }
                    topBar()
                }
            },
            snackbarHost = snackbarHost,
            floatingActionButton = floatingActionButton,
            content = { insets ->
                Box(Modifier.fillMaxSize().padding(insets).decoratePage()) { content(PaddingValues(0.dp)) }
            }
        )
    }
}
