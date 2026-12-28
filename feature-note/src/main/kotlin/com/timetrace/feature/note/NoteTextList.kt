package com.timetrace.feature.note

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

internal enum class NoteListKind { CHECKLIST, BULLET, NUMBERED }

internal data class NoteLineInfo(
    val kind: NoteListKind?,
    val level: Int,
    val prefixLength: Int,
    val checked: Boolean,
    val divider: Boolean
)

private const val MAX_NUMBER = 999_999_999

// ---------------------------------------------------------------------------
// Line parsing
// ---------------------------------------------------------------------------

private class PL(
    val info: NoteLineInfo,
    val indent: Int,
    val symbol: Char,
    val number: Int,
    val delim: Char,
    val markdown: Boolean
)

private fun parsePL(line: String): PL {
    if (line.trimEnd() == "---") {
        return PL(NoteLineInfo(null, 1, 0, false, true), 0, ' ', 0, '.', false)
    }
    var i = 0
    var width = 0
    while (i < line.length && (line[i] == ' ' || line[i] == '\t')) {
        width += if (line[i] == '\t') 2 else 1
        i++
    }
    val level = if (width >= 2) 2 else 1
    val indent = i
    fun plain() = PL(NoteLineInfo(null, level, 0, false, false), indent, ' ', 0, '.', false)
    if (i >= line.length) return plain()
    val c = line[i]
    fun list(
        kind: NoteListKind,
        prefix: Int,
        checked: Boolean = false,
        number: Int = 0,
        delim: Char = '.',
        md: Boolean = false
    ) = PL(NoteLineInfo(kind, level, prefix, checked, false), indent, c, number, delim, md)

    if ((c == '☐' || c == '☑') && line.getOrNull(i + 1) == ' ') {
        return list(NoteListKind.CHECKLIST, i + 2, checked = c == '☑')
    }
    if (c == '-' || c == '*' || c == '+') {
        if (line.length >= i + 6 && line[i + 1] == ' ' && line[i + 2] == '[' &&
            (line[i + 3] == ' ' || line[i + 3] == 'x' || line[i + 3] == 'X') &&
            line[i + 4] == ']' && line[i + 5] == ' '
        ) {
            return list(NoteListKind.CHECKLIST, i + 6, checked = line[i + 3] != ' ', md = true)
        }
    }
    if ((c == '-' || c == '*' || c == '+' || c == '•' || c == '◦') && line.getOrNull(i + 1) == ' ') {
        return list(NoteListKind.BULLET, i + 2)
    }
    if (c in '0'..'9') {
        var j = i
        while (j < line.length && j - i < 9 && line[j] in '0'..'9') j++
        if (j < line.length && (line[j] == '.' || line[j] == ')') && line.getOrNull(j + 1) == ' ') {
            return list(
                NoteListKind.NUMBERED, j + 2,
                number = line.substring(i, j).toInt(), delim = line[j]
            )
        }
    }
    return plain()
}

internal fun parseNoteLine(line: String): NoteLineInfo = parsePL(line).info

private fun isListLine(line: String): Boolean = parsePL(line).info.kind != null

private fun String.startOfLine(offset: Int): Int = lastIndexOf('\n', offset - 1) + 1
private fun String.endOfLine(offset: Int): Int = indexOf('\n', offset).let { if (it == -1) length else it }

private fun TextRange.lastOffset(): Int = if (collapsed) max else max - 1

// ---------------------------------------------------------------------------
// Local editing window: only the contiguous list block around the touched
// lines is split, rewritten and joined; the rest of the text is never scanned.
// ---------------------------------------------------------------------------

private class Pt(var line: Int, var col: Int, var abs: Int, var inside: Boolean)

private class Win(private val full: String, from: Int, to: Int, selection: TextRange) {
    val ws: Int
    val we: Int
    val lines: MutableList<String>
    private val start: Pt
    private val end: Pt

    init {
        var s = full.startOfLine(from.coerceIn(0, full.length))
        while (s > 0) {
            val ps = full.startOfLine(s - 1)
            if (isListLine(full.substring(ps, s - 1))) s = ps else break
        }
        var e = full.endOfLine(to.coerceIn(0, full.length))
        while (e < full.length) {
            val ne = full.endOfLine(e + 1)
            if (isListLine(full.substring(e + 1, ne))) e = ne else break
        }
        ws = s
        we = maxOf(e, s)
        lines = full.substring(ws, we).split('\n').toMutableList()
        start = locate(selection.start)
        end = locate(selection.end)
    }

    private fun locate(off: Int): Pt {
        if (off < ws || off > we) return Pt(0, 0, off, false)
        var rem = off - ws
        var i = 0
        while (i < lines.size - 1 && rem > lines[i].length) {
            rem -= lines[i].length + 1
            i++
        }
        return Pt(i, rem, off, true)
    }

    fun lineOf(off: Int): Int {
        val p = locate(off)
        return if (p.inside) p.line else if (off < ws) 0 else lines.lastIndex
    }

    fun replaceLine(i: Int, new: String, oldPrefix: Int, newPrefix: Int) {
        lines[i] = new
        for (pt in arrayOf(start, end)) {
            if (pt.inside && pt.line == i) {
                val moved = if (pt.col >= oldPrefix) pt.col + newPrefix - oldPrefix else minOf(pt.col, newPrefix)
                pt.col = moved.coerceIn(0, new.length)
            }
        }
    }

    fun placeCaret(i: Int, col: Int) {
        for (pt in arrayOf(start, end)) {
            pt.inside = true
            pt.line = i
            pt.col = col
        }
    }

    fun build(): TextFieldValue {
        val body = lines.joinToString("\n")
        val delta = body.length - (we - ws)
        fun off(p: Pt): Int {
            if (!p.inside) return if (p.abs > we) p.abs + delta else p.abs
            var o = ws
            for (k in 0 until p.line) o += lines[k].length + 1
            return o + p.col
        }
        return TextFieldValue(
            full.substring(0, ws) + body + full.substring(we),
            TextRange(off(start), off(end))
        )
    }

    fun setChecked(i: Int, checked: Boolean) {
        val line = lines[i]
        val p = parsePL(line)
        if (p.info.kind != NoteListKind.CHECKLIST || p.info.checked == checked) return
        val idx = if (p.markdown) p.indent + 3 else p.indent
        val ch = if (p.markdown) (if (checked) 'x' else ' ') else (if (checked) '☑' else '☐')
        lines[i] = line.substring(0, idx) + ch + line.substring(idx + 1)
    }

    /** Level-2 checklist children of the level-1 line [i], plus the index where the group ends. */
    fun kidsOf(i: Int): Pair<List<Int>, Int> {
        val kids = mutableListOf<Int>()
        var j = i + 1
        while (j < lines.size) {
            val q = parsePL(lines[j]).info
            if (q.kind == null || q.level == 1) break
            if (q.kind == NoteListKind.CHECKLIST) kids += j
            j++
        }
        return kids to j
    }

    fun toggle(i: Int) {
        val info = parsePL(lines[i]).info
        val target = !info.checked
        setChecked(i, target)
        if (info.level == 1) kidsOf(i).first.forEach { setChecked(it, target) }
        link()
    }

    fun normalize() {
        renumber()
        link()
    }

    private fun renumber() {
        var n1 = 0
        var n2 = 0
        for (i in lines.indices) {
            val p = parsePL(lines[i])
            val info = p.info
            if (info.kind == null) {
                n1 = 0
                n2 = 0
                continue
            }
            val numbered = info.kind == NoteListKind.NUMBERED
            val n = if (info.level == 1) {
                n2 = 0
                if (numbered) {
                    n1 = (n1 + 1).coerceAtMost(MAX_NUMBER)
                    n1
                } else {
                    n1 = 0
                    0
                }
            } else {
                if (numbered) {
                    n2 = (n2 + 1).coerceAtMost(MAX_NUMBER)
                    n2
                } else {
                    n2 = 0
                    0
                }
            }
            if (n == 0 || p.number == n) continue
            val line = lines[i]
            val head = n.toString() + p.delim + " "
            replaceLine(
                i, line.substring(0, p.indent) + head + line.substring(info.prefixLength),
                info.prefixLength, p.indent + head.length
            )
        }
    }

    fun link() {
        var i = 0
        while (i < lines.size) {
            val info = parsePL(lines[i]).info
            if (info.kind == NoteListKind.CHECKLIST && info.level == 1) {
                val (kids, next) = kidsOf(i)
                if (kids.isNotEmpty()) setChecked(i, kids.all { parsePL(lines[it]).info.checked })
                i = next
            } else {
                i++
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Toolbar actions
// ---------------------------------------------------------------------------

internal fun TextFieldValue.changeNoteList(kind: NoteListKind?): TextFieldValue {
    if (composition != null) return this
    val last = selection.lastOffset()
    val w = Win(text, selection.min, last, selection)
    val range = w.lineOf(selection.min)..w.lineOf(last)
    val multi = range.last > range.first
    val eligible = range.filter { i ->
        val line = w.lines[i]
        !parsePL(line).info.divider && (!multi || line.isNotBlank())
    }
    if (eligible.isEmpty()) return this
    val remove = kind == null || eligible.all { parsePL(w.lines[it]).info.kind == kind }
    var changed = false
    for (i in eligible) {
        val line = w.lines[i]
        val p = parsePL(line)
        val info = p.info
        if (remove) {
            if (info.kind == null) continue
            w.replaceLine(i, line.substring(info.prefixLength), info.prefixLength, 0)
            changed = true
        } else {
            if (info.kind == kind) continue
            val base = when (kind) {
                NoteListKind.CHECKLIST -> "- [ ] "
                NoteListKind.BULLET -> "- "
                else -> "1. "
            }
            val oldPrefix = if (info.kind == null) p.indent else info.prefixLength
            val new = line.substring(0, p.indent) + base + line.substring(oldPrefix)
            w.replaceLine(i, new, oldPrefix, p.indent + base.length)
            changed = true
        }
    }
    if (!changed) return this
    w.normalize()
    return w.build()
}

internal fun TextFieldValue.indentNoteList(increase: Boolean): TextFieldValue {
    if (composition != null) return this
    val last = selection.lastOffset()
    val w = Win(text, selection.min, last, selection)
    var changed = false
    for (i in w.lineOf(selection.min)..w.lineOf(last)) {
        val line = w.lines[i]
        val p = parsePL(line)
        val info = p.info
        if (info.kind == null) continue
        if (increase == (info.level == 2)) continue
        val indent = if (increase) "  " else ""
        w.replaceLine(
            i, indent + line.substring(p.indent), info.prefixLength,
            indent.length + info.prefixLength - p.indent
        )
        changed = true
    }
    if (!changed) return this
    w.normalize()
    return w.build()
}

internal fun TextFieldValue.noteListLevels(): Set<Int> {
    val last = selection.lastOffset().coerceAtLeast(selection.min)
    val end = text.endOfLine(last)
    var pos = text.startOfLine(selection.min)
    val levels = mutableSetOf<Int>()
    while (pos <= end) {
        val le = text.endOfLine(pos)
        val info = parsePL(text.substring(pos, le)).info
        if (info.kind != null) levels += info.level
        pos = le + 1
    }
    return levels
}

internal fun TextFieldValue.insertNoteDivider(): TextFieldValue {
    if (composition != null) return this
    val t = text.removeRange(selection.min, selection.max)
    val c = selection.min
    val ls = t.startOfLine(c)
    val le = t.endOfLine(c)
    val blank = t.substring(ls, le).isBlank()
    return if (blank) {
        if (le < t.length) {
            TextFieldValue(t.substring(0, ls) + "---" + t.substring(le), TextRange(ls + 4))
        } else {
            TextFieldValue(t.substring(0, ls) + "---\n", TextRange(ls + 4))
        }
    } else if (le < t.length) {
        TextFieldValue(t.substring(0, le) + "\n---" + t.substring(le), TextRange(le + 5))
    } else {
        TextFieldValue(t + "\n---\n", TextRange(t.length + 5))
    }
}

// ---------------------------------------------------------------------------
// Checklist toggling
// ---------------------------------------------------------------------------

// Returns the offset where the line's checklist marker starts, or null when
// the line is not a checklist item.
internal fun String.checklistMarkerAt(offset: Int): Int? {
    if (offset !in 0..length) return null
    val ls = startOfLine(offset)
    val p = parsePL(substring(ls, endOfLine(offset)))
    return if (p.info.kind == NoteListKind.CHECKLIST) ls + p.indent else null
}

internal fun TextFieldValue.canToggleChecklist(): Boolean =
    composition == null && text.checklistMarkerAt(selection.min) != null

internal fun TextFieldValue.toggleChecklistAt(markerOffset: Int): TextFieldValue {
    if (composition != null || markerOffset !in 0..text.length) return this
    val ls = text.startOfLine(markerOffset)
    val p = parsePL(text.substring(ls, text.endOfLine(markerOffset)))
    if (p.info.kind != NoteListKind.CHECKLIST || markerOffset - ls >= p.info.prefixLength) return this
    val w = Win(text, markerOffset, markerOffset, selection)
    w.toggle(w.lineOf(markerOffset))
    return w.build()
}

internal fun TextFieldValue.toggleChecklist(): TextFieldValue =
    if (composition != null) this
    else text.checklistMarkerAt(selection.min)?.let(::toggleChecklistAt) ?: this

internal fun TextFieldValue.insertNoteText(insertion: String): TextFieldValue {
    if (composition != null) return this
    return TextFieldValue(
        text.replaceRange(selection.min, selection.max, insertion),
        TextRange(selection.min + insertion.length)
    )
}

// ---------------------------------------------------------------------------
// Input events
// ---------------------------------------------------------------------------

internal fun continueNoteList(before: TextFieldValue, after: TextFieldValue): TextFieldValue {
    val cursor = before.selection.start
    if (before.composition != null || after.composition != null || !before.selection.collapsed ||
        !after.selection.collapsed || after.selection.start != cursor + 1 ||
        after.text.length != before.text.length + 1 || after.text.getOrNull(cursor) != '\n' ||
        !after.text.regionMatches(0, before.text, 0, cursor) ||
        !after.text.regionMatches(cursor + 1, before.text, cursor, before.text.length - cursor)
    ) return after

    val text = before.text
    val ls = text.startOfLine(cursor)
    val le = text.endOfLine(cursor)
    val line = text.substring(ls, le)
    val p = parsePL(line)
    val info = p.info
    val kind = info.kind ?: return after
    if (cursor < ls + info.prefixLength) return after

    if (line.substring(info.prefixLength).isBlank()) {
        val w = Win(text, cursor, cursor, before.selection)
        val i = w.lineOf(cursor)
        if (info.level == 2) {
            val shifted = line.substring(p.indent)
            w.replaceLine(i, shifted, info.prefixLength, info.prefixLength - p.indent)
            w.placeCaret(i, shifted.length)
        } else {
            w.replaceLine(i, "", info.prefixLength, 0)
            w.placeCaret(i, 0)
        }
        w.normalize()
        return w.build()
    }

    val next = line.substring(0, p.indent) + when (kind) {
        NoteListKind.CHECKLIST -> if (p.markdown) "${p.symbol} [ ] " else "☐ "
        NoteListKind.BULLET -> "${p.symbol} "
        NoteListKind.NUMBERED -> "${(p.number + 1).coerceAtMost(MAX_NUMBER)}${p.delim} "
    }
    val newCursor = cursor + 1 + next.length
    val updated = after.text.replaceRange(cursor + 1, cursor + 1, next)
    val w = Win(updated, cursor, newCursor, TextRange(newCursor))
    w.normalize()
    return w.build()
}

private fun removeLine(t: String, ls: Int, le: Int): TextFieldValue = when {
    le < t.length -> TextFieldValue(t.removeRange(ls, le + 1), TextRange(ls))
    ls > 0 -> TextFieldValue(t.removeRange(ls - 1, le), TextRange(ls - 1))
    else -> TextFieldValue("", TextRange(0))
}

private fun noteBackspace(before: TextFieldValue, after: TextFieldValue): TextFieldValue? {
    val t = before.text
    val c = before.selection.start
    val ls = t.startOfLine(c)
    val le = t.endOfLine(c)
    val info = parsePL(t.substring(ls, le)).info
    fun isBackspace() = after.text.length == t.length - 1 &&
        after.text.regionMatches(0, t, 0, c - 1) &&
        after.text.regionMatches(c - 1, t, c, t.length - c)

    if (info.divider && c == le) {
        return if (isBackspace()) removeLine(t, ls, le) else null
    }
    if (c == ls && ls > 0) {
        val ps = t.startOfLine(ls - 1)
        if (parsePL(t.substring(ps, ls - 1)).info.divider && isBackspace()) {
            return TextFieldValue(t.removeRange(ps, ls), TextRange(ps))
        }
        return null
    }
    if (info.kind != null && c - ls == info.prefixLength && isBackspace()) {
        val w = Win(t, c, c, before.selection)
        val i = w.lineOf(c)
        w.replaceLine(i, t.substring(ls + info.prefixLength, le), info.prefixLength, 0)
        w.normalize()
        return w.build()
    }
    return null
}

private fun dividerSelectionInput(before: TextFieldValue, after: TextFieldValue): TextFieldValue? {
    val t = before.text
    val s = before.selection
    val ls = t.startOfLine(s.min)
    val le = t.endOfLine(s.min)
    if (s.min != ls || s.max < le || s.max > minOf(le + 1, t.length)) return null
    if (!parsePL(t.substring(ls, le)).info.divider) return null
    if (!after.selection.collapsed) return null
    val caret = after.selection.start
    if (caret < ls || caret > after.text.length) return null
    if (!after.text.regionMatches(0, t, 0, ls) ||
        after.text.length - caret != t.length - s.max ||
        !after.text.regionMatches(caret, t, s.max, t.length - s.max)
    ) return null
    val typed = after.text.substring(ls, caret)
    if (typed.isEmpty()) {
        return if (s.max == le) removeLine(t, ls, le) else after
    }
    val nextBlank = le < t.length && t.endOfLine(le + 1) == le + 1
    return if (nextBlank) {
        TextFieldValue(t.substring(0, le) + "\n" + typed + t.substring(le + 1), TextRange(le + 1 + typed.length))
    } else {
        TextFieldValue(t.substring(0, le) + "\n" + typed + t.substring(le), TextRange(le + 1 + typed.length))
    }
}

internal fun applyNoteInput(before: TextFieldValue, after: TextFieldValue): TextFieldValue {
    if (before.composition != null || after.composition != null) return after
    val bs = before.selection
    val a = after.selection
    if (!bs.collapsed) {
        dividerSelectionInput(before, after)?.let { return it }
        val t = before.text
        if (a.collapsed && a.start == bs.min &&
            after.text.length == t.length - (bs.max - bs.min)
        ) {
            val nl = t.indexOf('\n', bs.min)
            if (nl in bs.min until bs.max &&
                after.text.regionMatches(0, t, 0, bs.min) &&
                after.text.regionMatches(bs.min, t, bs.max, t.length - bs.max)
            ) {
                val w = Win(after.text, a.start, a.start, a)
                w.normalize()
                return w.build()
            }
        }
        return after
    }
    if (a.collapsed) {
        val c = bs.start
        if (a.start == c + 1 && after.text.length == before.text.length + 1) {
            return continueNoteList(before, after)
        }
        if (c > 0 && a.start == c - 1 && after.text.length == before.text.length - 1) {
            noteBackspace(before, after)?.let { return it }
        }
    }
    return after
}
