package com.timetrace.feature.note

import android.view.WindowManager.LayoutParams
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.timetrace.core.ui.components.FloatingGlassMenuSurface
import com.timetrace.core.ui.components.rememberTopGlassBackdrop
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.theme.LocalMotion
import com.timetrace.core.ui.theme.captureSnapshot
import kotlinx.coroutines.launch

internal data class NoteMenuItem(
    val title: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoteOverflowMenu(
    items: List<NoteMenuItem>,
    enabled: Boolean = true,
    secure: Boolean = false,
    description: String = "更多",
    preserveIme: Boolean = false,
    aboveAnchor: Boolean = false,
    triggerIcon: ImageVector = Icons.Outlined.MoreVert,
    liveBackdrop: BackdropState? = null,
    modifier: Modifier = Modifier,
    triggerIconModifier: Modifier = Modifier
) {
    val motion = LocalMotion.current
    val scope = rememberCoroutineScope()
    val glassBackdrop = rememberTopGlassBackdrop(liveBackdrop)
    val menuShape = RoundedCornerShape(22.dp)
    val menuBorder = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    val keepKeyboard = preserveIme && WindowInsets.isImeVisible
    var open by remember { mutableStateOf(false) }
    var menuSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var openedOverKeyboard by remember { mutableStateOf(false) }
    fun closeMenu() {
        open = false
        menuSnapshot = null
    }
    LaunchedEffect(enabled) { if (!enabled) closeMenu() }
    val density = LocalDensity.current
    var anchorTop by remember { mutableStateOf(0f) }
    Box(modifier.onGloballyPositioned {
        anchorTop = it.positionInWindow().y
    }) {
        IconButton(
            onClick = {
                openedOverKeyboard = keepKeyboard
                if (glassBackdrop != null) {
                    scope.launch {
                        menuSnapshot = glassBackdrop.captureSnapshot()
                        open = true
                    }
                } else {
                    menuSnapshot = null
                    open = true
                }
            },
            enabled = enabled
        ) {
            Icon(triggerIcon, contentDescription = description, modifier = triggerIconModifier)
        }
        val properties = if (openedOverKeyboard) {
                // Keep the popup focusable and touch-modal without attaching it to the IME.
                // Capture this choice at open so an inset change cannot switch the window flags.
                val inputFlags = LayoutParams.FLAG_ALT_FOCUSABLE_IM or LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                PopupProperties(
                    flags = if (secure) inputFlags or LayoutParams.FLAG_SECURE else inputFlags,
                    inheritSecurePolicy = !secure,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true
                )
            } else PopupProperties(
                focusable = true,
                securePolicy = if (secure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit
            )
        val renderItems: @Composable (List<NoteMenuItem>, Boolean) -> Unit = { list, showDivider ->
            list.forEachIndexed { index, item ->
                if (showDivider && item.destructive && index > 0 && !list[index - 1].destructive) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    )
                }
                val colors = if (item.destructive) MenuDefaults.itemColors(
                    textColor = MaterialTheme.colorScheme.error,
                    leadingIconColor = MaterialTheme.colorScheme.error
                ) else MenuDefaults.itemColors()
                DropdownMenuItem(
                    text = { Text(item.title) },
                    leadingIcon = { Icon(item.icon, contentDescription = null) },
                    colors = colors,
                    onClick = {
                        closeMenu()
                        item.onClick()
                    }
                )
            }
        }
        val useGlassPopup = glassBackdrop != null && menuSnapshot != null
        // Leave composition immediately on lock, including the popup's exit animation.
        if (enabled && open && (aboveAnchor || useGlassPopup)) {
            val normalItems = items.filterNot { it.destructive }
            val destructiveItems = items.filter { it.destructive }
            val gap = with(density) { 6.dp.roundToPx() }
            val shadowPad = 16.dp
            val shadowPadPx = with(density) { shadowPad.roundToPx() }
            val position = remember(gap, shadowPadPx, aboveAnchor) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection,
                        popupContentSize: IntSize
                    ): IntOffset {
                        val rawX = if (layoutDirection == LayoutDirection.Ltr) {
                            anchorBounds.right - (popupContentSize.width - shadowPadPx)
                        } else {
                            anchorBounds.left - shadowPadPx
                        }
                        val freeWidth = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
                        val freeHeight = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
                        val y = if (aboveAnchor) {
                            (anchorBounds.top - (popupContentSize.height - shadowPadPx) - gap).coerceIn(0, freeHeight)
                        } else {
                            val below = anchorBounds.bottom + gap - shadowPadPx
                            if (below <= freeHeight) {
                                below.coerceAtLeast(0)
                            } else {
                                (anchorBounds.top - (popupContentSize.height - shadowPadPx) - gap).coerceIn(0, freeHeight)
                            }
                        }
                        return IntOffset(rawX.coerceIn(0, freeWidth), y)
                    }
                }
            }
            Popup(position, onDismissRequest = ::closeMenu, properties = properties) {
                val reveal = remember { Animatable(if (motion.reduced) 1f else 0f) }
                LaunchedEffect(Unit) {
                    if (!motion.reduced) {
                        reveal.animateTo(
                            1f,
                            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)
                        )
                    }
                }
                val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                BoxWithConstraints {
                    val maxMenuWidth = (maxWidth - shadowPad * 2).coerceIn(0.dp, 280.dp)
                    val maxMenuHeight = if (aboveAnchor) {
                        val room = with(density) { anchorTop.toDp() }
                        (room - 36.dp - shadowPad * 2).coerceIn(48.dp, 360.dp)
                    } else 420.dp
                    val normalMaxHeight = if (destructiveItems.isNotEmpty()) {
                        (maxMenuHeight - 64.dp).coerceAtLeast(48.dp)
                    } else maxMenuHeight
                    val originX = if (isRtl) 0f else 1f
                    val originY = if (aboveAnchor) 1f else 0f
                    val p = reveal.value.coerceIn(0f, 1f)
                    val menuAlpha = (p / 0.55f).coerceIn(0f, 1f)
                    val menuScale = 0.88f + 0.12f * p
                    val scaleModifier = if (!motion.reduced && p < 0.999f) {
                        Modifier.graphicsLayer {
                            alpha = menuAlpha
                            scaleX = menuScale
                            scaleY = menuScale
                            transformOrigin = TransformOrigin(originX, originY)
                        }
                    } else {
                        Modifier
                    }
                    val sourceOrigin = glassBackdrop?.originOnScreen ?: Offset.Zero
                    Box(Modifier.padding(shadowPad)) {
                        Column(
                            modifier = scaleModifier
                                .widthIn(min = minOf(156.dp, maxMenuWidth), max = maxMenuWidth)
                                .width(IntrinsicSize.Max),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (normalItems.isNotEmpty()) {
                                FloatingGlassMenuSurface(
                                    snapshot = menuSnapshot,
                                    sourceOriginOnScreen = sourceOrigin,
                                    shape = menuShape,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        Modifier.fillMaxWidth()
                                            .heightIn(max = normalMaxHeight)
                                            .verticalScroll(rememberScrollState())
                                            .padding(vertical = 8.dp)
                                    ) { renderItems(normalItems, false) }
                                }
                            }
                            if (destructiveItems.isNotEmpty()) {
                                FloatingGlassMenuSurface(
                                    snapshot = menuSnapshot,
                                    sourceOriginOnScreen = sourceOrigin,
                                    shape = if (destructiveItems.size == 1) CircleShape else menuShape,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        Modifier.fillMaxWidth()
                                            .padding(vertical = if (destructiveItems.size == 1) 4.dp else 8.dp)
                                    ) { renderItems(destructiveItems, false) }
                                }
                            }
                        }
                    }
                }
            }
        } else if (enabled && !aboveAnchor && !useGlassPopup) DropdownMenu(
            expanded = open,
            onDismissRequest = ::closeMenu,
            offset = DpOffset(0.dp, 6.dp),
            shape = menuShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
            border = menuBorder,
            shadowElevation = 8.dp,
            properties = properties
        ) { renderItems(items, true) }
    }
}
