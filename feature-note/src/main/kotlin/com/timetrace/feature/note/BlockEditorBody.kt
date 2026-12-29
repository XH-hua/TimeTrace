package com.timetrace.feature.note

import android.view.inputmethod.InputConnectionWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.timetrace.core.ui.theme.LocalThemeAccent

internal class BlockMeasure {
    val requester = FocusRequester()
    var top by mutableFloatStateOf(Float.NaN)
    var layout by mutableStateOf<TextLayoutResult?>(null)
}

internal class BodyMeasures {
    val rows = mutableStateMapOf<Int, BlockMeasure>()

    fun ready(doc: BlockDoc) = doc.blocks.all { block ->
        val row = rows[block.id]
        row != null && row.top.isFinite() && row.layout?.layoutInput?.text?.text == block.text
    }

    fun topAt(at: BlockDoc): Float {
        val row = rows.getValue(at.current.id)
        val layout = requireNotNull(row.layout)
        return row.top + layout.getLineTop(layout.getLineForOffset(at.end))
    }

    fun visibleOffset(doc: BlockDoc, source: String, top: Float): Int {
        val i = doc.blocks.indexOfLast { rows.getValue(it.id).top <= top }.coerceAtLeast(0)
        val row = rows.getValue(doc.blocks[i].id)
        val layout = requireNotNull(row.layout)
        val line = layout.getLineForVerticalPosition((top - row.top).coerceAtLeast(0f))
        return doc.focus(i, layout.getLineStart(line)).sourceOffset(source)
    }
}

// Some soft keyboards send deleteSurroundingText instead of a DEL key event.
// A field at offset zero has nothing to delete, so onValueChange alone misses it.
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun BoundaryInput(onBackspace: () -> Boolean, content: @Composable () -> Unit) {
    val backspace by rememberUpdatedState(onBackspace)
    val interceptor = remember {
        PlatformTextInputInterceptor { request, next ->
            next.startInputMethod(PlatformTextInputMethodRequest { info ->
                object : InputConnectionWrapper(request.createInputConnection(info), false) {
                    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean =
                        (beforeLength == 1 && afterLength == 0 && backspace()) ||
                            super.deleteSurroundingText(beforeLength, afterLength)

                    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean =
                        (beforeLength == 1 && afterLength == 0 && backspace()) ||
                            super.deleteSurroundingTextInCodePoints(beforeLength, afterLength)
                }
            })
        }
    }
    InterceptPlatformTextInput(interceptor, content)
}

@Composable
internal fun BlockEditorBody(
    history: NoteEditHistory,
    measures: BodyMeasures,
    style: TextStyle,
    firstLine: VisualTransformation,
    readOnly: Boolean,
    scroll: ScrollState,
    onFocus: (Boolean) -> Unit,
    onChange: (refocus: Boolean, scrollToCaret: Boolean) -> Unit,
    readingMode: Boolean = false,
    onLinkClick: (DetectedLink, Int, Int) -> Unit = { _, _, _ -> }
) {
    val fields = history.fields
    val doc = fields.doc
    var focused by remember { mutableStateOf<Int?>(null) }
    fun boundaryDelete(): Boolean {
        val state = history.fields
        val at = state.doc
        if (readOnly || state.inTitle || state.composition != null || focused != at.current.id ||
            at.start != 0 || at.end != 0 || at.index == 0 && at.current is Paragraph) return false
        history.transform { backspace() }
        onChange(true, true)
        return true
    }
    val colors = MaterialTheme.colorScheme
    val accent = LocalThemeAccent.current
    val line = with(LocalDensity.current) { style.lineHeight.toDp() }
    val feedback = com.timetrace.core.ui.components.rememberAppHaptics()
    BoundaryInput(::boundaryDelete) {
        doc.blocks.forEachIndexed { index, block ->
            key(block.id) {
                val row = remember { BlockMeasure() }
                DisposableEffect(measures) {
                    measures.rows[block.id] = row
                    onDispose { measures.rows.remove(block.id) }
                }
                val checked = block is CheckItem && block.checked
                val divider = block is Divider
                val selectedLine = divider && focused == block.id && !readOnly
                val active = doc.index == index
                val links = if (divider) emptyList() else remember(block.text, readingMode) {
                    if (readingMode) detectLinks(block.text) else emptyList()
                }
                val base = if (index == 0 && block is Paragraph) firstLine else VisualTransformation.None
                val transformation = if (links.isEmpty()) base else remember(base, block.text, links, accent) {
                    val linkStyle = SpanStyle(color = accent, textDecoration = TextDecoration.Underline)
                    VisualTransformation { text ->
                        val original = base.filter(text)
                        if (text.text != block.text) original else TransformedText(buildAnnotatedString {
                            append(original.text)
                            links.forEach { addStyle(linkStyle, it.start, it.end) }
                        }, OffsetMapping.Identity)
                    }
                }
                val linkTap by rememberUpdatedState { link: DetectedLink, offset: Int ->
                    onLinkClick(link, index, offset)
                }
                val tapModifier = if (links.isEmpty()) Modifier else Modifier.pointerInput(block.id, block.text, readingMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        if (currentEvent.changes.size != 1) return@awaitEachGesture
                        val downPos = down.position
                        val downTime = down.uptimeMillis
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes.singleOrNull()
                                ?: break
                            if (change.id != down.id || (change.position - downPos).getDistance() > viewConfiguration.touchSlop ||
                                change.uptimeMillis - downTime >= viewConfiguration.longPressTimeoutMillis) break
                            if (change.pressed) continue
                            val layout = row.layout ?: break
                            val lineIndex = layout.getLineForVerticalPosition(change.position.y)
                            if (change.position.y !in layout.getLineTop(lineIndex)..layout.getLineBottom(lineIndex) ||
                                change.position.x !in layout.getLineLeft(lineIndex)..layout.getLineRight(lineIndex)) break
                            val offset = layout.getOffsetForPosition(change.position)
                            val link = linkAt(links, offset) ?: break
                            change.consume()
                            linkTap(link, offset)
                            break
                        }
                    }
                }
                val rowModifier = when (block) {
                    is HeadingItem -> Modifier.padding(top = if (index > 0) 6.dp else 0.dp, bottom = 2.dp)
                    is QuoteItem -> Modifier.drawBehind {
                        val inset = 3.dp.toPx()
                        drawRoundRect(
                            color = accent.copy(alpha = 0.65f),
                            topLeft = Offset(0f, inset),
                            size = Size(inset, (size.height - 2 * inset).coerceAtLeast(0f)),
                            cornerRadius = CornerRadius(1.5.dp.toPx())
                        )
                    }
                    else -> Modifier
                }
                Row(Modifier.fillMaxWidth().then(rowModifier)) {
                    if (block is CheckItem) {
                        Box(
                            Modifier.width(32.dp).height(line).focusProperties { canFocus = false }
                                .toggleable(checked, enabled = !readOnly, role = Role.Checkbox) {
                                    history.transform { toggleCheck(index) }
                                    if (it) feedback.tick()
                                    onChange(false, false)
                                },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Icon(
                                if (checked) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                if (checked) "已完成" else "未完成",
                                Modifier.size(22.dp),
                                tint = if (checked) colors.primary else colors.onSurfaceVariant
                            )
                        }
                    } else if (block.kind != null) {
                        Text(
                            if (block is OrderedItem) "${block.number}." else "•",
                            Modifier.widthIn(min = 24.dp).padding(end = 6.dp),
                            style = style, color = colors.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = if (active) fields.body else TextFieldValue(block.text),
                        onValueChange = { value ->
                            val live = history.fields.doc
                            if ((live.current.id != block.id || history.fields.inTitle) && value.text == block.text) {
                                history.selectBlock(index)
                            }
                            val current = history.fields.doc
                            if (current.current.id == block.id && !history.fields.inTitle &&
                                (!readOnly || value.text == block.text)) {
                                val changed = value.text != current.current.text
                                history.updateBody(value)
                                onChange(history.fields.doc.current.id != block.id, changed && value.selection.collapsed)
                            }
                        },
                        onTextLayout = { row.layout = it },
                        readOnly = readOnly,
                        visualTransformation = transformation,
                        textStyle = when {
                            block is HeadingItem -> style.copy(
                                fontSize = (style.fontSize.value + 3f).sp,
                                lineHeight = (style.lineHeight.value + 4f).sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            block is QuoteItem -> style.copy(color = colors.onSurfaceVariant)
                            checked -> style.copy(
                                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                                textDecoration = TextDecoration.LineThrough
                            )
                            else -> style
                        },
                        cursorBrush = SolidColor(if (divider) Color.Transparent else colors.primary),
                        modifier = Modifier.weight(1f)
                            .then(if (block is QuoteItem) Modifier.padding(start = 12.dp, top = 2.dp, bottom = 2.dp) else Modifier)
                            .onGloballyPositioned { row.top = it.localToRoot(Offset.Zero).y + scroll.value }
                            .then(tapModifier)
                            .focusRequester(row.requester)
                            .onPreviewKeyEvent {
                                it.type == KeyEventType.KeyDown && it.key == Key.Backspace && boundaryDelete()
                            }
                            .onFocusChanged {
                                if (it.isFocused) {
                                    focused = block.id
                                    history.selectBlock(index)
                                    onFocus(true)
                                } else if (focused == block.id) {
                                    focused = null
                                    onFocus(false)
                                }
                            },
                        decorationBox = { inner ->
                            if (divider) {
                                Box(
                                    Modifier.fillMaxWidth().height(line)
                                        .background(if (selectedLine) colors.primaryContainer else Color.Transparent,
                                            RoundedCornerShape(6.dp))
                                        .semantics {
                                            contentDescription = "分割线"
                                            selected = selectedLine
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    inner()
                                    HorizontalDivider(
                                        thickness = if (selectedLine) 2.dp else 1.dp,
                                        color = if (selectedLine) colors.primary else colors.outline
                                    )
                                }
                            } else {
                                Box(Modifier.fillMaxWidth()) {
                                    if (doc.blocks.size == 1 && block is Paragraph && block.text.isEmpty()) {
                                        Text("开始记录…", style = style, color = colors.onSurfaceVariant.copy(alpha = 0.6f))
                                    }
                                    inner()
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
