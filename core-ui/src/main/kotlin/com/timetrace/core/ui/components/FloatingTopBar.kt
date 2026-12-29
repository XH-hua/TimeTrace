package com.timetrace.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.*

/** Provided only to chrome, never to the content that is recording the source. */
internal val LocalTopBackdrop = staticCompositionLocalOf<BackdropState?> { null }

@Composable
fun FloatingCapsule(
    modifier: Modifier = Modifier,
    liveBackdrop: BackdropState?,
    shape: Shape = CircleShape,
    content: @Composable () -> Unit
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (liveBackdrop != null) {
            KyantGlassSurface(liveBackdrop, shape, KyantGlassRole.CHROME,
                Modifier.matchParentSize(), showFixedEdgeLight = true)
        } else {
            Box(Modifier.matchParentSize().background(panelColor(elevated = true), shape))
        }
        content()
    }
}

/** Transparent layout. Only buttons have hit targets, so gaps stay scrollable. */
@Composable
fun FloatingTopRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingTopBar(
    title: @Composable () -> Unit,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    colors: TopAppBarColors = appTopBarColors(),
    searchField: Boolean = false
) {
    val backdrop = LocalTopBackdrop.current
    if (backdrop == null) {
        TopAppBar(title = title, navigationIcon = navigationIcon ?: {}, actions = actions ?: {}, colors = colors)
        return
    }
    BoxWithConstraints(Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets)) {
        val actionLimit = maxWidth * .58f
        FloatingTopRow {
            if (navigationIcon != null) FloatingCapsule(liveBackdrop = backdrop, content = navigationIcon)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                FloatingCapsule(liveBackdrop = backdrop) {
                    val inset = if (searchField) Modifier else Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    Box(Modifier.heightIn(min = 48.dp).then(inset), contentAlignment = Alignment.Center) {
                        ProvideTextStyle(MaterialTheme.typography.titleMedium, title)
                    }
                }
            }
            if (actions != null) {
                FloatingCapsule(liveBackdrop = backdrop) {
                    Row(
                        Modifier.widthIn(max = actionLimit).horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions
                    )
                }
            }
        }
    }
}

/** A single shared surface for related secondary controls, e.g. day navigation. */
@Composable
fun FloatingBarGroup(content: @Composable ColumnScope.() -> Unit) {
    val backdrop = LocalTopBackdrop.current
    if (backdrop == null) Column(content = content)
    else FloatingCapsule(
        Modifier.padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
        backdrop, RoundedCornerShape(24.dp)
    ) { Column(content = content) }
}

/**
 * A detail page owns one source for all floating controls. When a screen already
 * records its list for a FAB/selection bar it passes that source, keeping the
 * sampling surfaces outside the recorded subtree. Secure pages record paper only.
 */
@Composable
fun FloatingScaffold(
    topBar: @Composable () -> Unit,
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.background,
    existingSource: BackdropState? = null,
    paperOnly: Boolean = false,
    content: @Composable (PaddingValues) -> Unit
) {
    val liquid = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS &&
        LocalVisualCapabilities.current.liquidGlass
    val backdrop = existingSource ?: rememberBackdropState()
    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var barHeight by remember(density, statusBar) { mutableStateOf(statusBar + 64.dp) }
    val useTierPaper = containerColor == MaterialTheme.colorScheme.background
    Scaffold(
        modifier = if (useTierPaper) Modifier.tierPaper() else Modifier,
        containerColor = if (useTierPaper) Color.Transparent else containerColor,
        topBar = { if (!liquid) topBar() },
        snackbarHost = snackbarHost,
        floatingActionButton = floatingActionButton
    ) { insets ->
        val frame = if (liquid) Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(bottom = insets.calculateBottomPadding())
        else Modifier.padding(insets)
        Box(Modifier.fillMaxSize().then(frame).clipToBounds()) {
            if (liquid && paperOnly) Box(Modifier.fillMaxSize().backdropSource(backdrop).tierPaper())
            val source = if (liquid && !paperOnly && existingSource == null)
                Modifier.backdropSource(backdrop).tierPaper() else Modifier
            Box(Modifier.fillMaxSize().then(source).decoratePage(protectStatus = liquid)) {
                content(PaddingValues(top = if (liquid) barHeight else 0.dp))
            }
            if (liquid) {
                CompositionLocalProvider(LocalTopBackdrop provides backdrop) {
                    Box(Modifier.fillMaxWidth().onSizeChanged { barHeight = with(density) { it.height.toDp() } }) {
                        topBar()
                    }
                }
            }
        }
    }
}
