package com.timetrace.feature.note

import android.view.WindowManager.LayoutParams
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.timetrace.core.ui.theme.LocalMotion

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
    modifier: Modifier = Modifier,
    triggerIconModifier: Modifier = Modifier
) {
    val motion = LocalMotion.current
    val menuShape = RoundedCornerShape(20.dp)
    val menuBorder = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    val keepKeyboard = preserveIme && WindowInsets.isImeVisible
    var open by remember { mutableStateOf(false) }
    var openedOverKeyboard by remember { mutableStateOf(false) }
    LaunchedEffect(enabled) { if (!enabled) open = false }
    val density = LocalDensity.current
    var anchorTop by remember { mutableStateOf(0f) }
    Box(modifier.then(if (aboveAnchor) Modifier.onGloballyPositioned {
        anchorTop = it.positionInWindow().y
    } else Modifier)) {
        IconButton(
            onClick = {
                openedOverKeyboard = keepKeyboard
                open = true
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
        val entries: @Composable () -> Unit = {
            items.forEachIndexed { index, item ->
                if (item.destructive && index > 0 && !items[index - 1].destructive) {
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
                        open = false
                        item.onClick()
                    }
                )
            }
        }
        // Leave composition immediately on lock, including the popup's exit animation.
        if (enabled && aboveAnchor && open) {
            val gap = with(density) { 4.dp.roundToPx() }
            val sideMargin = with(density) { 8.dp.roundToPx() }
            val position = remember(gap, sideMargin) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection,
                        popupContentSize: IntSize
                    ): IntOffset {
                        val x = if (layoutDirection == LayoutDirection.Ltr) anchorBounds.right - popupContentSize.width
                            else anchorBounds.left
                        val freeWidth = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
                        val margin = minOf(sideMargin, freeWidth / 2)
                        return IntOffset(
                            x.coerceIn(margin, freeWidth - margin),
                            (anchorBounds.top - popupContentSize.height - gap).coerceAtLeast(0)
                        )
                    }
                }
            }
            Popup(position, onDismissRequest = { open = false }, properties = properties) {
                val reveal = remember { Animatable(if (motion.reduced) 1f else 0.86f) }
                LaunchedEffect(Unit) {
                    if (!motion.reduced) {
                        reveal.animateTo(
                            1f,
                            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                }
                BoxWithConstraints {
                    val maxMenuWidth = (maxWidth - 16.dp).coerceIn(0.dp, 280.dp)
                    Surface(
                        modifier = Modifier.graphicsLayer {
                            scaleX = reveal.value
                            scaleY = reveal.value
                            alpha = ((reveal.value - 0.86f) / 0.14f).coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(1f, 1f)
                        },
                        shape = menuShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
                        border = menuBorder,
                        shadowElevation = 8.dp
                    ) {
                        val room = with(density) { anchorTop.toDp() }
                        Column(
                            Modifier.widthIn(min = minOf(128.dp, maxMenuWidth), max = maxMenuWidth)
                                .width(IntrinsicSize.Max)
                                .heightIn(max = (room - 36.dp).coerceIn(48.dp, 360.dp))
                                .verticalScroll(rememberScrollState()).padding(vertical = 8.dp)
                        ) { entries() }
                    }
                }
            }
        } else if (enabled && !aboveAnchor) DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            offset = DpOffset(0.dp, 6.dp),
            shape = menuShape,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
            border = menuBorder,
            shadowElevation = 8.dp,
            properties = properties
        ) { entries() }
    }
}
