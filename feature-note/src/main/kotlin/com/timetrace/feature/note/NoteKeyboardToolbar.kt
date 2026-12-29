package com.timetrace.feature.note

import com.timetrace.core.ui.components.FloatingCapsule as NoteEditorCapsule
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.selected
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.timetrace.core.ui.theme.BackdropState
import com.timetrace.core.ui.theme.KyantGlassRole
import com.timetrace.core.ui.theme.LocalMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** 跨键盘隐藏保留的会话临时拖动位置；调用者在 noteId 改变时重建。 */
internal class NoteToolbarDock {
    /** true = 吸附右侧。默认键盘右上角。 */
    var right by mutableStateOf(true)

    /** 0 = 顶部，1 = 底部（可用范围内的比例）。 */
    var yFraction by mutableFloatStateOf(1f)
}

private val CircleSize = 48.dp
private val SlotSize = 48.dp
private const val SlotCount = 5
private val EdgeMargin = 12.dp
private val BottomMargin = 8.dp

internal enum class DateStampKind(val label: String) {
    DATE_TIME("日期时间"),
    DATE("仅日期"),
    TIME("仅时间")
}

private enum class SubMenu { NONE, LIST, STAMP }

@Composable
internal fun NoteKeyboardToolbar(
    activeKind: ListKind?,
    rememberedKind: ListKind,
    onList: (ListKind) -> Unit,
    onDivider: () -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
    liveBackdrop: BackdropState? = null,
    dock: NoteToolbarDock = remember { NoteToolbarDock() },
    rememberedStamp: DateStampKind = DateStampKind.DATE_TIME,
    onInsertStamp: (DateStampKind) -> Unit = {},
    activeHeading: Boolean = false,
    activeQuote: Boolean = false,
    onHeading: () -> Unit = {},
    onQuote: () -> Unit = {},
) {
    val reduced = LocalMotion.current.reduced
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var menu by remember(expanded, activeKind) { mutableStateOf(SubMenu.NONE) }

    fun toggleMenu(value: SubMenu) {
        menu = if (menu == value) SubMenu.NONE else value
    }

    BoxWithConstraints(modifier = modifier) {
        val circlePx = with(density) { CircleSize.toPx() }
        val edgePx = with(density) { EdgeMargin.toPx() }
        val bottomPx = with(density) { BottomMargin.toPx() }
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        val minY = edgePx
        val maxY = (maxH - bottomPx - circlePx).coerceAtLeast(minY)
        val leftX = edgePx
        val rightX = (maxW - edgePx - circlePx).coerceAtLeast(leftX)

        fun targetX(right: Boolean) = if (right) rightX else leftX
        fun targetY(fraction: Float) = minY + (maxY - minY) * fraction.coerceIn(0f, 1f)

        val posX = remember { Animatable(targetX(dock.right)) }
        val posY = remember { Animatable(targetY(dock.yFraction)) }
        val stretch = remember { Animatable(1f) }
        var dragging by remember { mutableStateOf(false) }

        // 尺寸或停靠变化后重新对齐。
        LaunchedEffect(maxW, maxH, dock.right, dock.yFraction) {
            if (!dragging) {
                posX.snapTo(targetX(dock.right))
                posY.snapTo(targetY(dock.yFraction))
            }
        }

        // 先拉伸再收稳。
        LaunchedEffect(expanded) {
            if (reduced) {
                stretch.snapTo(1f)
            } else {
                stretch.animateTo(1.1f, tween(90))
                stretch.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                )
            }
        }

        val slotWidth = minOf(SlotSize, (maxWidth - EdgeMargin * 2).coerceAtLeast(SlotSize) / SlotCount)
        val width by animateDpAsState(
            targetValue = if (expanded) slotWidth * SlotCount else CircleSize,
            animationSpec = if (reduced) tween(0) else tween(240),
            label = "noteToolbarWidth",
        )
        val pressScale by animateFloatAsState(
            targetValue = if (dragging) 0.94f else 1f,
            animationSpec = if (reduced) tween(0) else spring(stiffness = Spring.StiffnessMedium),
            label = "noteToolbarPress",
        )
        val widthPx = with(density) { width.toPx() }

        fun settle(rawX: Float, rawY: Float) {
            val right = rawX + circlePx / 2f > maxW / 2f
            val y = rawY.coerceIn(minY, maxY)
            val fraction = if (maxY > minY) (y - minY) / (maxY - minY) else 0f
            dock.right = right
            dock.yFraction = fraction
            scope.launch {
                dragging = false
                if (reduced) {
                    posX.snapTo(targetX(right))
                    posY.snapTo(targetY(fraction))
                } else {
                    launch { posX.animateTo(targetX(right), spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) }
                    launch { posY.animateTo(targetY(fraction), spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) }
                    stretch.animateTo(1.12f, tween(100))
                    stretch.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                }
            }
        }

        val collapseDesc = "收起排版工具"
        val expandDesc = "展开排版工具"

        Box(
            modifier = Modifier
                .offset {
                    val anchor = if (dock.right) posX.value + circlePx - widthPx else posX.value
                    val x = anchor.coerceIn(0f, (maxW - widthPx).coerceAtLeast(0f))
                    IntOffset(x.roundToInt(), posY.value.roundToInt())
                }
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale * stretch.value
                    transformOrigin = TransformOrigin(if (dock.right) 1f else 0f, 0.5f)
                }
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction(if (expanded) collapseDesc else expandDesc) {
                            onExpandedChange(!expanded)
                            true
                        },
                    )
                },
        ) {
            NoteEditorCapsule(
                modifier = Modifier
                    .width(width)
                    .height(CircleSize),
                liveBackdrop = liveBackdrop,
                role = KyantGlassRole.FLOATING_BUTTON,
            ) {
                if (!expanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(maxW, maxH) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragging = true
                                        scope.launch {
                                            posX.stop()
                                            posY.stop()
                                        }
                                    },
                                    onDragEnd = { settle(posX.value, posY.value) },
                                    onDragCancel = { settle(posX.value, posY.value) },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        scope.launch {
                                            posX.snapTo((posX.value + amount.x).coerceIn(0f, (maxW - circlePx).coerceAtLeast(0f)))
                                            posY.snapTo((posY.value + amount.y).coerceIn(minY, maxY))
                                        }
                                    },
                                )
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onExpandedChange(true) }
                            .semantics { contentDescription = expandDesc },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(dock.right) {
                                var total = androidx.compose.ui.geometry.Offset.Zero
                                detectDragGestures(
                                    onDragStart = { total = androidx.compose.ui.geometry.Offset.Zero },
                                    onDragEnd = {
                                        val outward = if (dock.right) total.x else -total.x
                                        val down = total.y
                                        val slop = 24.dp.toPx()
                                        if ((outward > slop && abs(total.x) > abs(total.y)) ||
                                            (down > slop && abs(total.y) >= abs(total.x))
                                        ) {
                                            onExpandedChange(false)
                                        }
                                    },
                                    onDrag = { _, amount -> total += amount },
                                )
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ToolSlot(Icons.Outlined.Title, "小标题", slotWidth, active = activeHeading) {
                            menu = SubMenu.NONE
                            onHeading()
                        }
                        ToolSlot(Icons.Outlined.FormatQuote, "引用", slotWidth, active = activeQuote) {
                            menu = SubMenu.NONE
                            onQuote()
                        }
                        ToolSlot(rememberedKind.icon, rememberedKind.label, slotWidth,
                            active = activeKind == rememberedKind,
                            onLongClickLabel = "选择列表类型",
                            onLongClick = { toggleMenu(SubMenu.LIST) }) {
                            menu = SubMenu.NONE
                            onList(rememberedKind)
                        }
                        ToolSlot(Icons.Outlined.HorizontalRule, "分割线", slotWidth) {
                            menu = SubMenu.NONE
                            onDivider()
                        }
                        ToolSlot(Icons.Outlined.Schedule, rememberedStamp.label, slotWidth,
                            onLongClickLabel = "选择日期时间格式",
                            onLongClick = { toggleMenu(SubMenu.STAMP) }) {
                            menu = SubMenu.NONE
                            onInsertStamp(rememberedStamp)
                        }
                    }
                }
            }
        }
        // A sibling in the same window keeps the IME, secure flag and backdrop coordinates.
        if (expanded && menu != SubMenu.NONE) {
            val stampFont = MaterialTheme.typography.labelMedium.fontSize
            val maxMenuWidth = (maxWidth - EdgeMargin * 2).coerceAtLeast(SlotSize)
            val menuWidth = if (menu == SubMenu.STAMP) {
                val chipWidth = with(density) { stampFont.toDp() } * 4 + 24.dp
                (chipWidth * DateStampKind.entries.size).coerceAtMost(maxMenuWidth)
            } else (SlotSize * ListKind.entries.size).coerceAtMost(maxMenuWidth)
            val menuPx = with(density) { menuWidth.toPx() }
            NoteEditorCapsule(
                liveBackdrop = liveBackdrop,
                modifier = Modifier.offset {
                    val anchor = if (dock.right) posX.value + circlePx - menuPx else posX.value
                    val step = circlePx + bottomPx
                    val y = if (posY.value >= step) posY.value - step else posY.value + step
                    IntOffset(anchor.coerceIn(0f, (maxW - menuPx).coerceAtLeast(0f)).roundToInt(),
                        y.coerceIn(0f, maxY).roundToInt())
                }
            ) {
                Row(Modifier.width(menuWidth)) {
                    if (menu == SubMenu.LIST) {
                        ListKind.entries.forEach { kind ->
                            ToolSlot(kind.icon, kind.label, SlotSize, active = kind == rememberedKind) {
                                menu = SubMenu.NONE
                                onList(kind)
                            }
                        }
                    } else {
                        DateStampKind.entries.forEach { stamp ->
                            val active = stamp == rememberedStamp
                            Box(
                                Modifier.weight(1f).height(SlotSize)
                                    .clip(CircleShape)
                                    .then(if (active) Modifier.background(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                    ) else Modifier)
                                    .clickable {
                                        menu = SubMenu.NONE
                                        onInsertStamp(stamp)
                                    }
                                    .semantics { selected = active },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stamp.label, style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                        else LocalContentColor.current)
                            }
                        }
                    }
                }
            }
        }
    }
}

private val ListKind.icon get() = when (this) {
    ListKind.CHECK -> Icons.Outlined.CheckBox
    ListKind.BULLET -> Icons.AutoMirrored.Outlined.FormatListBulleted
    ListKind.ORDERED -> Icons.Outlined.FormatListNumbered
}
private val ListKind.label get() = when (this) {
    ListKind.CHECK -> "勾选清单"
    ListKind.BULLET -> "无序列表"
    ListKind.ORDERED -> "有序列表"
}

@Composable
private fun ToolSlot(
    icon: ImageVector,
    description: String,
    slotWidth: androidx.compose.ui.unit.Dp,
    active: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    hasLongPressHint: Boolean = onLongClick != null,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(slotWidth).height(SlotSize)
            .then(
                if (active) Modifier.background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f), CircleShape)
                else Modifier
            )
            .combinedClickable(
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .semantics { contentDescription = description; selected = active },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp).wrapContentSize(),
            tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else LocalContentColor.current)
        if (hasLongPressHint) {
            Box(Modifier.align(Alignment.BottomEnd).padding(end = 9.dp, bottom = 9.dp)
                .size(3.5.dp).background(LocalContentColor.current.copy(alpha = 0.45f), CircleShape))
        }
    }
}
