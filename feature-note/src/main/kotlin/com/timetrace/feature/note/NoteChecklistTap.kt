package com.timetrace.feature.note

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private const val ZERO_WIDTH = '\u200B'
private const val GLYPH_UNCHECKED = '\u2610'
private const val GLYPH_CHECKED = '\u2611'
private const val GLYPH_BULLET_1 = '\u2022'
private const val GLYPH_BULLET_2 = '\u25E6'

private fun TextUnit.scaled(factor: Float): TextUnit = when {
    isSp -> (value * factor).sp
    isEm -> (value * factor).em
    else -> factor.em
}

private fun firstNonSpace(text: String, from: Int, to: Int): Int {
    var i = from
    while (i < to && (text[i] == ' ' || text[i] == '\t')) i++
    return i
}

/**
 * Display-only Markdown-ish list rendering. Output length always equals input length and the
 * offset mapping is the identity: hidden prefix characters become zero-width characters.
 */
internal class NoteListPresentation(
    val titleSpan: SpanStyle?,
    val color: Color,
    val fontSize: TextUnit
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val src = text.text
        val n = src.length
        if (n == 0) return TransformedText(text, OffsetMapping.Identity)

        val chars = src.toCharArray()
        val spans = ArrayList<SpanRange>()
        val paragraphs = ArrayList<ParaRange>()
        val doneStyle = SpanStyle(
            color = color.copy(alpha = 0.45f),
            textDecoration = TextDecoration.LineThrough
        )
        val hiddenStyle = SpanStyle(color = Color.Transparent)

        var lineStart = 0
        var first = true
        while (lineStart <= n) {
            var lineEnd = src.indexOf('\n', lineStart)
            if (lineEnd < 0) lineEnd = n
            if (lineEnd > lineStart) {
                val handled = processLine(src, chars, lineStart, lineEnd, spans, paragraphs, doneStyle, hiddenStyle)
                if (first && !handled) {
                    titleSpan?.let { spans.add(SpanRange(it, lineStart, lineEnd)) }
                }
            }
            first = false
            if (lineEnd >= n) break
            lineStart = lineEnd + 1
        }

        val builder = AnnotatedString.Builder(n)
        builder.append(String(chars))
        // Keep original span/paragraph styles from the incoming text (normally none).
        text.spanStyles.forEach { builder.addStyle(it.item, it.start, it.end) }
        paragraphs.forEach { builder.addStyle(it.style, it.start, it.end) }
        spans.forEach { builder.addStyle(it.style, it.start, it.end) }
        return TransformedText(builder.toAnnotatedString(), OffsetMapping.Identity)
    }

    private fun processLine(
        src: String,
        chars: CharArray,
        ls: Int,
        le: Int,
        spans: MutableList<SpanRange>,
        paragraphs: MutableList<ParaRange>,
        doneStyle: SpanStyle,
        hiddenStyle: SpanStyle
    ): Boolean {
        // Cheap pre-filter: plain words can never start a marker or divider.
        val p0 = firstNonSpace(src, ls, le)
        if (p0 >= le) return false
        if (src[p0].isLetter()) return false

        val info = parseNoteLine(src.substring(ls, le))
        if (info.divider) {
            spans.add(SpanRange(hiddenStyle, ls, le))
            return true
        }
        val kind = info.kind ?: return false
        val p = p0 - ls
        val len = le - ls
        val pl = info.prefixLength.coerceIn(0, len)
        if (pl <= p) return false

        for (i in 0 until p) chars[ls + i] = ZERO_WIDTH

        val hang: Float
        when (kind) {
            NoteListKind.NUMBERED -> {
                hang = ((pl - p) * 0.5f).coerceAtLeast(1.2f)
            }
            else -> {
                val glyph = when (kind) {
                    NoteListKind.CHECKLIST -> if (info.checked) GLYPH_CHECKED else GLYPH_UNCHECKED
                    else -> if (info.level >= 2) GLYPH_BULLET_2 else GLYPH_BULLET_1
                }
                chars[ls + p] = glyph
                if (p + 1 < pl) chars[ls + p + 1] = ' '
                for (i in p + 2 until pl) chars[ls + i] = ZERO_WIDTH
                hang = 1.35f
                if (kind == NoteListKind.CHECKLIST) {
                    spans.add(SpanRange(SpanStyle(color = color), ls + p, ls + p + 1))
                }
            }
        }
        if (kind == NoteListKind.CHECKLIST && info.checked && le > ls + pl) {
            spans.add(SpanRange(doneStyle, ls + pl, le))
        }

        val indent = if (info.level >= 2) 1.6f else 0f
        paragraphs.add(
            ParaRange(
                ParagraphStyle(
                    textIndent = TextIndent(
                        firstLine = fontSize.scaled(indent),
                        restLine = fontSize.scaled(indent + hang)
                    )
                ),
                // Include the line break so the paragraph ends with it and no extra blank
                // line appears; the final unterminated/empty trailing line stays unstyled.
                ls, if (le < src.length) le + 1 else le
            )
        )
        return true
    }

    override fun equals(other: Any?): Boolean =
        other is NoteListPresentation && other.titleSpan == titleSpan &&
            other.color == color && other.fontSize == fontSize

    override fun hashCode(): Int {
        var h = titleSpan?.hashCode() ?: 0
        h = 31 * h + color.hashCode()
        h = 31 * h + fontSize.hashCode()
        return h
    }

    private class SpanRange(val style: SpanStyle, val start: Int, val end: Int)
    private class ParaRange(val style: ParagraphStyle, val start: Int, val end: Int)
}

private class DividerCache {
    var text: String? = null
    var ranges: IntArray = IntArray(0) // start,end pairs (end exclusive, newline excluded)

    fun rangesFor(value: String): IntArray {
        if (text === value) return ranges
        val out = ArrayList<Int>()
        var ls = 0
        val n = value.length
        while (ls <= n) {
            var le = value.indexOf('\n', ls)
            if (le < 0) le = n
            if (le - ls >= 3) {
                val p = firstNonSpace(value, ls, le)
                if (p < le && value[p] == '-' && parseNoteLine(value.substring(ls, le)).divider) {
                    out.add(ls)
                    out.add(le)
                }
            }
            if (le >= n) break
            ls = le + 1
        }
        text = value
        ranges = out.toIntArray()
        return ranges
    }
}

/** Draws horizontal rules for standalone `---` lines. Raw characters stay invisible. */
internal fun Modifier.noteDividerLines(
    layout: () -> TextLayoutResult?,
    value: () -> TextFieldValue,
    color: Color
): Modifier = composed {
    val cache = remember { DividerCache() }
    drawWithContent {
        val l = layout()
        val v = value()
        if (l != null && l.layoutInput.text.text.length == v.text.length) {
            val r = cache.rangesFor(v.text)
            if (r.isNotEmpty()) {
                val sel = v.selection
                val stroke = 1.dp.toPx()
                val width = l.size.width.toFloat()
                var i = 0
                while (i < r.size) {
                    val s = r[i]
                    val e = r[i + 1]
                    i += 2
                    val line = l.getLineForOffset(s)
                    val top = l.getLineTop(line)
                    val bottom = l.getLineBottom(line)
                    if (!sel.collapsed && sel.min <= s && sel.max >= e) {
                        drawRect(
                            color = color.copy(alpha = 0.18f),
                            topLeft = Offset(0f, top),
                            size = Size(width, bottom - top)
                        )
                    }
                    val y = (top + bottom) / 2f
                    drawLine(color, Offset(0f, y), Offset(width, y), strokeWidth = stroke)
                }
            }
        }
        drawContent()
    }
}

/** Nearest insertion offsets are not exact glyph hits; check the actual checkbox bounds. */
internal fun checkboxMarkerHit(
    text: String,
    nearestOffset: Int,
    position: Offset,
    bounds: (Int) -> Rect
): Int? {
    val marker = text.checklistMarkerAt(nearestOffset) ?: return null
    return marker.takeIf { bounds(marker).contains(position) }
}

internal fun checklistTapSampleIsShort(
    start: Offset,
    current: Offset,
    elapsedMs: Long,
    touchSlop: Float,
    longPressTimeoutMs: Long
): Boolean = elapsedMs in 0 until longPressTimeoutMs &&
    (current - start).getDistance() <= touchSlop

private class TapTarget(val marker: Int, val dividerStart: Int, val dividerEnd: Int) {
    val isDivider get() = marker < 0
}

private fun tapTarget(
    value: TextFieldValue,
    layout: TextLayoutResult?,
    position: Offset,
    pad: Float
): TapTarget? {
    if (layout == null || value.composition != null ||
        layout.layoutInput.text.text.length != value.text.length ||
        position.x < 0 || position.y < 0 ||
        position.x >= layout.size.width || position.y >= layout.size.height
    ) return null
    val text = value.text
    val n = text.length
    if (n == 0) return null

    // Divider: the whole visual line band is the target (the raw chars are invisible).
    // The raw line must start exactly at this visual line, so a naturally wrapped
    // continuation can never be mistaken for a divider.
    val vStart = layout.getLineStart(layout.getLineForVerticalPosition(position.y)).coerceIn(0, n)
    val rawStart = if (vStart == 0) 0 else text.lastIndexOf('\n', vStart - 1) + 1
    if (rawStart == vStart) {
        var dEnd = text.indexOf('\n', vStart)
        if (dEnd < 0) dEnd = n
        if (dEnd - vStart >= 3 && firstNonSpace(text, vStart, dEnd) < dEnd &&
            text[firstNonSpace(text, vStart, dEnd)] == '-' &&
            parseNoteLine(text.substring(vStart, dEnd)).divider
        ) {
            return TapTarget(-1, vStart, dEnd)
        }
    }

    val nearest = layout.getOffsetForPosition(position).coerceIn(0, n)
    val ls = if (nearest == 0) 0 else text.lastIndexOf('\n', nearest - 1) + 1
    var le = text.indexOf('\n', ls)
    if (le < 0) le = n
    if (le <= ls) return null
    val p = firstNonSpace(text, ls, le)
    if (p >= le) return null
    val info = parseNoteLine(text.substring(ls, le))
    if (info.kind != NoteListKind.CHECKLIST) return null
    val box = layout.getBoundingBox(p)
    // Vertical tolerance is fine, but extending toward the body would turn a tap
    // on its first character into a checkbox action.
    val hit = Rect(box.left, box.top - pad, box.right, box.bottom + pad)
    return if (hit.contains(position)) TapTarget(p, 0, 0) else null
}

/**
 * Initial-pass observer: touches nothing until a down lands exactly on a checkbox glyph or a
 * divider line. Moves, long presses and multi-touch are never consumed; only the release of a
 * validated short tap is consumed (so the text field does not request focus / show the IME).
 */
internal fun Modifier.noteChecklistTap(
    key: Any,
    isAllowed: () -> Boolean,
    value: () -> TextFieldValue,
    layout: () -> TextLayoutResult?,
    scrollPosition: () -> Int,
    onTap: (marker: Int, expectedText: String) -> Unit,
    onDivider: (start: Int, end: Int) -> Unit = { _, _ -> }
): Modifier = pointerInput(key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (down.type != PointerType.Touch || !isAllowed()) return@awaitEachGesture
        val before = value()
        val target = tapTarget(before, layout(), down.position, 6.dp.toPx())
            ?: return@awaitEachGesture
        val scrollAtDown = scrollPosition()
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            val valid = isAllowed() && scrollPosition() == scrollAtDown &&
                event.changes.none { it.id != down.id && (it.pressed || it.previousPressed) } &&
                checklistTapSampleIsShort(
                    down.position, change.position, change.uptimeMillis - down.uptimeMillis,
                    viewConfiguration.touchSlop, viewConfiguration.longPressTimeoutMillis
                )
            if (!valid) return@awaitEachGesture
            if (!change.pressed) {
                change.consume()
                if (target.isDivider) onDivider(target.dividerStart, target.dividerEnd)
                else onTap(target.marker, before.text)
                return@awaitEachGesture
            }
        }
    }
}
