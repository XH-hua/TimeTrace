package com.timetrace.feature.note

import android.view.WindowManager.LayoutParams
import androidx.compose.foundation.layout.Box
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
    preserveIme: Boolean = false
) {
    val keepKeyboard = preserveIme && WindowInsets.isImeVisible
    var open by remember { mutableStateOf(false) }
    var openedOverKeyboard by remember { mutableStateOf(false) }
    LaunchedEffect(enabled) { if (!enabled) open = false }
    Box {
        IconButton(
            onClick = {
                openedOverKeyboard = keepKeyboard
                open = true
            },
            enabled = enabled
        ) {
            Icon(Icons.Outlined.MoreVert, contentDescription = description)
        }
        // Leave composition immediately on lock, including the popup's exit animation.
        if (enabled) DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            offset = DpOffset(0.dp, 4.dp),
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
            shadowElevation = 3.dp,
            properties = if (openedOverKeyboard) {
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
        ) {
            items.forEachIndexed { index, item ->
                if (item.destructive && index > 0 && !items[index - 1].destructive) HorizontalDivider()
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
    }
}
