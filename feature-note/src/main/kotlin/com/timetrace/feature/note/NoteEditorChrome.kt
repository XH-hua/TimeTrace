package com.timetrace.feature.note

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.core.graphics.ColorUtils
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.ui.components.AccentSlider
import com.timetrace.core.ui.components.AccentTextButton
import com.timetrace.core.ui.components.AppAlertDialog
import com.timetrace.core.ui.components.FloatingCapsule as NoteEditorCapsule
import com.timetrace.core.ui.components.FloatingGlassMenuSurface
import com.timetrace.core.ui.components.rememberTopGlassBackdrop
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.theme.KyantGlassRole
import com.timetrace.core.ui.theme.LocalThemeAccent
import com.timetrace.core.ui.theme.NoteColorCustomSwatches
import com.timetrace.core.ui.theme.captureSnapshot
import com.timetrace.core.ui.theme.resolveNoteColorMark
import com.timetrace.core.ui.theme.resolveNoteColorPreset
import kotlin.math.roundToInt

/** Shared footer for public and private editors: location on the left, filtered character count on the right. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun NoteEditorFooter(
    liveBackdrop: BackdropState?,
    folderName: String?,
    wordCount: Int,
    enabled: Boolean,
    onChooseFolder: () -> Unit
) {
    if (WindowInsets.isImeVisible) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).padding(end = 12.dp)) {
            NoteEditorCapsule(liveBackdrop = liveBackdrop, role = KyantGlassRole.FLOATING_BUTTON) {
                Row(
                    modifier = Modifier.clip(CircleShape)
                        .clickable(enabled = enabled, onClickLabel = "选择文件夹", onClick = onChooseFolder)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Folder, contentDescription = null, modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = folderName ?: "未分类",
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        @Composable fun Count(modifier: Modifier = Modifier) {
            Text("$wordCount 字", modifier, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (liveBackdrop != null) {
            NoteEditorCapsule(liveBackdrop = liveBackdrop, role = KyantGlassRole.FLOATING_BUTTON, interactive = false) {
                Count(Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        } else Count()
    }
}

private val NoteColorLabels = listOf("无颜色", "红色", "橙色", "黄色", "绿色", "蓝色", "紫色")

@Composable
internal fun NoteColorPickerMenu(
    current: NoteColor,
    recentCustomColors: List<Int>,
    enabled: Boolean,
    secure: Boolean,
    liveBackdrop: BackdropState?,
    onPick: (NoteColor) -> Unit,
    onOpenCustomPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backdrop = rememberTopGlassBackdrop(liveBackdrop)
    var open by remember(enabled, secure) { mutableStateOf(false) }
    Box(modifier) {
        IconButton(enabled = enabled, onClick = { open = true }) {
            Icon(
                Icons.Outlined.Palette,
                contentDescription = if (!current.isNone) "颜色标记（已设置）" else "颜色标记",
                tint = if (!current.isNone) resolveNoteColorMark(current.raw) else LocalContentColor.current
            )
        }
        if (enabled && open) {
            var snapshot by remember(backdrop) { mutableStateOf<ImageBitmap?>(null) }
            var ready by remember(backdrop) { mutableStateOf(backdrop == null) }
            LaunchedEffect(backdrop) {
                snapshot = backdrop?.captureSnapshot()
                ready = true
            }
            if (!ready) return@Box
            val pad = 12.dp
            val density = LocalDensity.current
            val position = remember(density) {
                with(density) { ColorMenuPosition(pad.roundToPx(), 6.dp.roundToPx()) }
            }
            Popup(
                popupPositionProvider = position,
                onDismissRequest = { open = false },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                    securePolicy = if (secure) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit
                )
            ) {
                Box(Modifier.padding(pad)) {
                    // The shared surface supplies the opaque fallback when no snapshot is available.
                    FloatingGlassMenuSurface(
                        snapshot = snapshot,
                        sourceOriginOnScreen = backdrop?.originOnScreen ?: Offset.Zero,
                        shape = RoundedCornerShape(26.dp)
                    ) {
                        ColorChoices(
                            current, recentCustomColors,
                            onPick = { open = false; onPick(it) },
                            onAdd = { open = false; onOpenCustomPicker() }
                        )
                    }
                }
            }
        }
    }
}

private class ColorMenuPosition(private val pad: Int, private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize
    ): IntOffset {
        val x = if (layoutDirection == LayoutDirection.Ltr) {
            anchorBounds.right + pad - popupContentSize.width
        } else anchorBounds.left - pad
        return IntOffset(
            x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            (anchorBounds.bottom + gap - pad).coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorChoices(
    current: NoteColor,
    recent: List<Int>,
    onPick: (NoteColor) -> Unit,
    onAdd: () -> Unit
) {
    val custom = (listOfNotNull(current.customArgb) + recent).distinct().take(6)
    Column(Modifier.padding(8.dp)) {
        FlowRow {
            NoteColor.entries.forEachIndexed { index, option ->
                ColorDot(
                    if (option.isNone) null else resolveNoteColorPreset(index),
                    NoteColorLabels[index], current == option
                ) { onPick(option) }
            }
            Box(
                Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onAdd),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Add, "自定义颜色", Modifier.size(20.dp), tint = LocalThemeAccent.current)
            }
        }
        if (custom.isNotEmpty()) {
            FlowRow(itemVerticalAlignment = Alignment.CenterVertically) {
                Text("自定义", Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.labelSmall)
                custom.forEach { argb ->
                    ColorDot(Color(argb), hexLabel(argb), current.customArgb == argb) {
                        onPick(NoteColor.custom(argb))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color?, label: String, active: Boolean, onClick: () -> Unit) {
    val accent = LocalThemeAccent.current
    Box(
        Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onClick)
            .semantics { contentDescription = label; selected = active }
            .padding(2.dp)
            .then(if (active) Modifier.border(2.dp, accent.copy(alpha = 0.7f), CircleShape) else Modifier)
            .padding(4.dp)
            .background(color ?: MaterialTheme.colorScheme.surfaceVariant, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (color == null) {
            Icon(Icons.Outlined.Close, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (active) {
            Icon(Icons.Outlined.Check, null, Modifier.size(14.dp),
                tint = if (color.luminance() > 0.179f) Color.Black else Color.White)
        }
    }
}

private fun hexLabel(argb: Int) = "#%06X".format(argb and 0xFFFFFF)

private fun toHsl(argb: Int) = FloatArray(3).also { ColorUtils.colorToHSL(argb, it) }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomNoteColorDialog(
    current: NoteColor,
    secure: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (NoteColor) -> Unit
) {
    val initial = current.customArgb ?: if (current.isPreset) {
        resolveNoteColorPreset(current.raw).toArgb()
    } else NoteColorCustomSwatches.first()
    var hsl by remember(initial) { mutableStateOf(toHsl(initial)) }
    val selectedArgb = ColorUtils.HSLToColor(hsl)
    AppAlertDialog(
        secure = secure,
        onDismissRequest = onDismiss,
        title = { Text("自定义颜色") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(Modifier.size(40.dp, 5.dp).background(Color(selectedArgb), CircleShape))
                        Text(hexLabel(selectedArgb), style = MaterialTheme.typography.titleMedium)
                    }
                }
                FlowRow(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    maxItemsInEachRow = 6,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    NoteColorCustomSwatches.forEach { argb ->
                        ColorDot(Color(argb), hexLabel(argb), selectedArgb == argb) { hsl = toHsl(argb) }
                    }
                }
                val ranges = listOf(0f..360f, 0.12f..0.85f, 0.30f..0.82f)
                listOf("色相", "饱和度", "亮度").forEachIndexed { index, label ->
                    val value = hsl[index].coerceIn(ranges[index])
                    val display = if (index == 0) "${value.roundToInt()}°" else "${(value * 100).roundToInt()}%"
                    Text("$label  $display", style = MaterialTheme.typography.labelMedium)
                    AccentSlider(
                        value = value,
                        valueRange = ranges[index],
                        modifier = Modifier.semantics { contentDescription = label },
                        onValueChange = { next ->
                            // Keep exact swatches until the first adjustment, then constrain all channels.
                            hsl = FloatArray(3) { if (it == index) next else hsl[it].coerceIn(ranges[it]) }
                        }
                    )
                }
            }
        },
        dismissButton = { AccentTextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            AccentTextButton(onClick = { onConfirm(NoteColor.custom(selectedArgb)) }) { Text("应用") }
        }
    )
}
