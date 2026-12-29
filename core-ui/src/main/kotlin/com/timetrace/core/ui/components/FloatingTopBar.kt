package com.timetrace.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.shadow.Shadow
import com.timetrace.core.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

/** Provided only to chrome, never to the content that is recording the source. */
internal val LocalTopBackdrop = staticCompositionLocalOf<BackdropState?> { null }

/** Returns [explicit] when supplied, otherwise the active Liquid Glass top-chrome backdrop. */
@Composable
fun rememberTopGlassBackdrop(explicit: BackdropState? = null): BackdropState? {
    val liquid = LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS &&
        LocalVisualCapabilities.current.liquidGlass
    return if (liquid) (explicit ?: LocalTopBackdrop.current) else null
}

@Composable
fun FloatingCapsule(
    modifier: Modifier = Modifier,
    liveBackdrop: BackdropState?,
    shape: Shape = CircleShape,
    role: KyantGlassRole = KyantGlassRole.FLOATING_BUTTON,
    interactive: Boolean = true,
    draggable: Boolean = false,
    content: @Composable () -> Unit
) {
    val motion = LocalMotion.current
    var held by remember { mutableStateOf(false) }
    var displacement by remember { mutableStateOf(Offset.Zero) }
    val press by animateFloatAsState(
        targetValue = if (held && interactive && !motion.reduced) 1f else 0f,
        animationSpec = motion.glassScale(held),
        label = "capsulePress"
    )
    val dx by animateFloatAsState(
        targetValue = if (draggable && !motion.reduced) displacement.x else 0f,
        animationSpec = motion.glassScale(held),
        label = "capsuleDragX"
    )
    val dy by animateFloatAsState(
        targetValue = if (draggable && !motion.reduced) displacement.y else 0f,
        animationSpec = motion.glassScale(held),
        label = "capsuleDragY"
    )
    val observeTouch = if (liveBackdrop != null && interactive) {
        Modifier.pointerInput(draggable, motion.reduced) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                held = true
                var crossedSlop = false
                try {
                    var change = down
                    while (true) {
                        if (draggable && !motion.reduced) {
                            val delta = change.position - down.position
                            if (!crossedSlop && delta.getDistance() > viewConfiguration.touchSlop) {
                                crossedSlop = true
                            }
                            val limit = 6.dp.toPx()
                            displacement = Offset(
                                (delta.x * 0.24f).coerceIn(-limit, limit),
                                (delta.y * 0.24f).coerceIn(-limit, limit)
                            )
                            if (crossedSlop) change.consume()
                        }
                        if (!change.pressed) break
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (event.changes.any { it.id != down.id && it.pressed }) break
                    }
                } finally {
                    held = false
                    displacement = Offset.Zero
                }
            }
        }
    } else Modifier
    val shift = if (draggable) Modifier.offset { IntOffset(dx.roundToInt(), dy.roundToInt()) } else Modifier

    Box(modifier.then(observeTouch), contentAlignment = Alignment.Center) {
        if (liveBackdrop != null) {
            KyantGlassSurface(
                liveBackdrop, shape, role,
                Modifier
                    .matchParentSize()
                    .then(shift)
                    .layout { measurable, constraints ->
                        val baseGrow = (3.5.dp * press).roundToPx()
                        val stretchX = if (draggable) (abs(dx) * 0.30f).roundToInt() else 0
                        val stretchY = if (draggable) (abs(dy) * 0.30f).roundToInt() else 0
                        val gx = baseGrow + stretchX
                        val gy = baseGrow + stretchY
                        val w = (constraints.maxWidth + gx * 2).coerceAtLeast(0)
                        val h = (constraints.maxHeight + gy * 2).coerceAtLeast(0)
                        val placeable = measurable.measure(Constraints.fixed(w, h))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(-gx, -gy)
                        }
                    },
                press = press,
                showFixedEdgeLight = true
            )
        } else {
            Box(Modifier.matchParentSize().background(panelColor(elevated = true), shape))
        }
        Box(shift) { content() }
    }
}

/**
 * Liquid Glass container for cross-window popup menus (e.g. NoteOverflowMenu).
 * Samples a one-shot [snapshot] aligned in screen space so HWUI never shares a RenderNode
 * across windows, while keeping the exact vibrancy + blur + lens glass look without a harsh rim.
 */
@Composable
fun FloatingGlassMenuSurface(
    snapshot: ImageBitmap?,
    sourceOriginOnScreen: Offset,
    shape: Shape = RoundedCornerShape(22.dp),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val liquid = snapshot != null &&
        LocalVisualSpec.current.style == VisualStyle.LIQUID_GLASS &&
        LocalVisualCapabilities.current.liquidGlass
    if (!liquid) {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            shadowElevation = 8.dp,
            content = content
        )
        return
    }
    val bottomMaterial = LocalBottomGlassMaterial.current
    val blurRadius = bottomMaterial.fab.blur
    val surfaceAlpha = bottomMaterial.fab.restingAlpha
    val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha)
    val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.35f
    val shadowSpec = if (darkSurface) {
        Shadow(radius = 16.dp, offset = DpOffset(0.dp, 4.dp), color = Color.Black.copy(alpha = 0.22f))
    } else {
        Shadow(radius = 14.dp, offset = DpOffset(0.dp, 4.dp), color = Color.Black.copy(alpha = 0.10f))
    }
    val backdrop = remember(snapshot, sourceOriginOnScreen) {
        SnapshotBackdrop(requireNotNull(snapshot), sourceOriginOnScreen)
    }
    Box(modifier) {
        Box(
            Modifier
                .matchParentSize()
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(blurRadius.toPx())
                        lens(12.dp.toPx(), 24.dp.toPx())
                    },
                    highlight = null,
                    shadow = { shadowSpec },
                    onDrawSurface = { drawRect(surfaceColor) },
                    onDrawFront = {
                        val maxRadius = size.minDimension / 2f
                        val radius = ((shape as? CornerBasedShape)?.topStart?.toPx(size, this) ?: maxRadius)
                            .coerceIn(0f, maxRadius)
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                                center = Offset(radius * 0.42f, radius * 0.18f),
                                radius = (radius * 0.72f).coerceAtLeast(1f)
                            ),
                            cornerRadius = CornerRadius(radius),
                            style = Stroke(width = 1.1.dp.toPx())
                        )
                    }
                )
        )
        Box(Modifier.clip(shape)) { content() }
    }
}

private class SnapshotBackdrop(
    private val image: ImageBitmap,
    private val sourceOriginOnScreen: Offset
) : Backdrop {
    override val isCoordinatesDependent: Boolean = true
    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?
    ) {
        val node = coordinates ?: return
        val offset = node.positionOnScreen() - sourceOriginOnScreen
        withTransform({ translate(-offset.x, -offset.y) }) {
            drawImage(image)
        }
    }
}

/**
 * Glass pill for the active segment inside a top-bar [FloatingBarGroup] (e.g. PrivacyFilterSwitch),
 * matching the bottom bar's selected-tab glass indicator when running in Liquid Glass mode.
 */
@Composable
fun FloatingSelectedPill(
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    content: @Composable () -> Unit
) {
    val backdrop = LocalTopBackdrop.current
    Box(modifier, contentAlignment = Alignment.Center) {
        if (backdrop != null) {
            KyantGlassSurface(
                backdrop, shape, KyantGlassRole.SELECTED_TAB,
                Modifier.matchParentSize(), showFixedEdgeLight = true
            )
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
    searchField: Boolean = false,
    middleContent: (@Composable BoxScope.() -> Unit)? = null
) {
    val backdrop = LocalTopBackdrop.current
    if (backdrop == null) {
        TopAppBar(title = title, navigationIcon = navigationIcon ?: {}, actions = actions ?: {}, colors = colors)
        return
    }
    BoxWithConstraints(Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets)) {
        val actionLimit = maxWidth * .58f
        FloatingTopRow {
            if (navigationIcon != null) {
                FloatingCapsule(
                    liveBackdrop = backdrop,
                    role = KyantGlassRole.FLOATING_BUTTON,
                    draggable = true,
                    content = navigationIcon
                )
            }
            if (middleContent != null) {
                FloatingCapsule(liveBackdrop = backdrop, interactive = searchField) {
                    val inset = if (searchField) Modifier else Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    Box(Modifier.heightIn(min = 48.dp).then(inset), contentAlignment = Alignment.Center) {
                        ProvideTextStyle(MaterialTheme.typography.titleMedium, title)
                    }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center, content = middleContent)
            } else {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    FloatingCapsule(liveBackdrop = backdrop, interactive = searchField) {
                        val inset = if (searchField) Modifier else Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        Box(Modifier.heightIn(min = 48.dp).then(inset), contentAlignment = Alignment.Center) {
                            ProvideTextStyle(MaterialTheme.typography.titleMedium, title)
                        }
                    }
                }
            }
            if (actions != null) {
                val density = LocalDensity.current
                var singleCircle by remember { mutableStateOf(false) }
                FloatingCapsule(
                    liveBackdrop = backdrop,
                    draggable = singleCircle,
                    modifier = Modifier.onSizeChanged {
                        singleCircle = it.width <= it.height + with(density) { 8.dp.roundToPx() }
                    }
                ) {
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
        Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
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
    RegisterPageBackdrop(backdrop.takeIf { liquid && !paperOnly })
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
                CompositionLocalProvider(LocalPageBackdrop provides backdrop.takeIf { liquid && !paperOnly }) {
                    content(PaddingValues(top = if (liquid) barHeight else 0.dp))
                }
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
