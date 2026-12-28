package com.timetrace.feature.note

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

internal enum class NoteListKind { CHECKLIST, BULLET, NUMBERED }

private val markerPattern = Regex("^(☐ |☑ |• |[1-9][0-9]{0,8}\\. )")

private data class ListMarker(val kind: NoteListKind, val text: String)

private fun marker(line: String): ListMarker? {
    val prefix = markerPattern.find(line)?.value ?: return null
    val kind = when (prefix.first()) {
        '☐', '☑' -> NoteListKind.CHECKLIST
        '•' -> NoteListKind.BULLET
        else -> NoteListKind.NUMBERED
    }
    return ListMarker(kind, prefix)
}

private fun String.startOfLine(offset: Int): Int = lastIndexOf('\n', offset - 1) + 1
private fun String.endOfLine(offset: Int): Int = indexOf('\n', offset).let { if (it == -1) length else it }

private fun ListMarker.number(): Int = text.substringBefore('.').toInt()

private fun String.previousNumber(lineStart: Int): Int? {
    if (lineStart == 0) return null
    val previousEnd = lineStart - 1
    val previous = marker(substring(startOfLine(previousEnd), previousEnd))
    return previous?.takeIf { it.kind == NoteListKind.NUMBERED }?.number()
}

// Rewrite only the adjacent numbered run after an explicit list action, never
// scan/reformat ordinary paragraphs. Existing cursor/selection precede this run.
private fun String.renumberFollowing(from: Int, nextNumber: Int): String {
    if (from >= length || this[from] != '\n') return this
    var position = from + 1
    var number = nextNumber
    val changed = StringBuilder()
    var end = position
    while (position < length && number <= 999_999_999) {
        val lineEnd = endOfLine(position)
        val line = substring(position, lineEnd)
        val old = marker(line)?.takeIf { it.kind == NoteListKind.NUMBERED } ?: break
        changed.append(number++).append(". ").append(line.substring(old.text.length))
        end = lineEnd
        if (lineEnd == length || lineEnd + 1 == length ||
            marker(substring(lineEnd + 1, endOfLine(lineEnd + 1)))?.kind != NoteListKind.NUMBERED
        ) break
        changed.append('\n')
        position = lineEnd + 1
    }
    return if (end == from + 1 && changed.isEmpty()) this
        else replaceRange(from + 1, end, changed.toString())
}

internal fun TextFieldValue.changeNoteList(kind: NoteListKind?): TextFieldValue {
    if (composition != null) return this
    val start = text.startOfLine(selection.min)
    val last = if (selection.collapsed) selection.max else selection.max - 1
    val end = text.endOfLine(last)
    val lines = text.substring(start, end).split('\n')
    val markers = lines.map(::marker)
    val remove = kind == null || markers.all { it?.kind == kind }
    val firstNumber = (text.previousNumber(start)?.plus(1) ?: 1).coerceAtMost(999_999_999)
    var oldStart = start
    var newStart = start
    var newMin = selection.min
    var newMax = selection.max
    fun relocate(offset: Int, oldLength: Int, oldPrefix: Int, newPrefix: Int): Int? {
        if (offset !in oldStart..(oldStart + oldLength)) return null
        if (offset == oldStart && !selection.collapsed) return newStart
        return newStart + newPrefix + (offset - oldStart - oldPrefix).coerceAtLeast(0)
    }
    val replacement = lines.mapIndexed { index, line ->
        val old = markers[index]
        val oldLength = old?.text?.length ?: 0
        val prefix = if (remove) "" else when (kind) {
            NoteListKind.CHECKLIST -> old?.takeIf { it.kind == kind }?.text ?: "☐ "
            NoteListKind.BULLET -> "• "
            NoteListKind.NUMBERED -> "${(firstNumber.toLong() + index).coerceAtMost(999_999_999)}. "
            null -> ""
        }
        relocate(selection.min, line.length, oldLength, prefix.length)?.let { newMin = it }
        relocate(selection.max, line.length, oldLength, prefix.length)?.let { newMax = it }
        oldStart += line.length + 1
        newStart += prefix.length + line.length - oldLength + 1
        prefix + line.substring(oldLength)
    }.joinToString("\n")
    if (!selection.collapsed && selection.max > end) newMax = start + replacement.length + 1
    var updated = text.replaceRange(start, end, replacement)
    if (!remove && kind == NoteListKind.NUMBERED) {
        updated = updated.renumberFollowing(start + replacement.length, firstNumber + lines.size)
    }
    val range = if (selection.reversed) TextRange(newMax, newMin) else TextRange(newMin, newMax)
    return TextFieldValue(updated, range)
}

// A checklist marker is a leading checkbox plus its separating space, not a
// checkbox symbol appearing in ordinary prose or a numbered/bulleted item.
internal fun String.checklistMarkerAt(offset: Int): Int? {
    if (offset !in 0..length) return null
    val start = startOfLine(offset)
    return start.takeIf {
        it + 1 < length && this[it] in "☐☑" && this[it + 1] == ' '
    }
}

internal fun TextFieldValue.canToggleChecklist(): Boolean =
    composition == null && text.checklistMarkerAt(selection.min) != null

internal fun TextFieldValue.toggleChecklistAt(markerOffset: Int): TextFieldValue {
    if (composition != null || text.checklistMarkerAt(markerOffset) != markerOffset) return this
    val replacement = if (text[markerOffset] == '☑') "☐" else "☑"
    return copy(text = text.replaceRange(markerOffset, markerOffset + 1, replacement))
}

internal fun TextFieldValue.toggleChecklist(): TextFieldValue =
    if (composition != null) this else text.checklistMarkerAt(selection.min)?.let(::toggleChecklistAt) ?: this

internal fun TextFieldValue.insertNoteText(insertion: String): TextFieldValue {
    if (composition != null) return this
    return TextFieldValue(
        text.replaceRange(selection.min, selection.max, insertion),
        TextRange(selection.min + insertion.length)
    )
}

internal fun continueNoteList(before: TextFieldValue, after: TextFieldValue): TextFieldValue {
    val cursor = before.selection.start
    if (before.composition != null || after.composition != null || !before.selection.collapsed ||
        !after.selection.collapsed || after.selection.start != cursor + 1 ||
        after.text.length != before.text.length + 1 || after.text.getOrNull(cursor) != '\n' ||
        !after.text.regionMatches(0, before.text, 0, cursor) ||
        !after.text.regionMatches(cursor + 1, before.text, cursor, before.text.length - cursor)) return after

    val text = before.text
    val start = text.startOfLine(cursor)
    val lineEnd = text.endOfLine(cursor)
    val line = text.substring(start, lineEnd)
    val marker = marker(line) ?: return after
    if (cursor < start + marker.text.length) return after
    if (line.substring(marker.text.length).isBlank()) {
        return TextFieldValue(text.removeRange(start, lineEnd), TextRange(start))
    }
    val next = when (marker.kind) {
        NoteListKind.CHECKLIST -> "☐ "
        NoteListKind.BULLET -> "• "
        NoteListKind.NUMBERED -> "${(marker.number() + 1).coerceAtMost(999_999_999)}. "
    }
    val newCursor = cursor + 1 + next.length
    var updated = after.text.replaceRange(cursor + 1, cursor + 1, next)
    if (marker.kind == NoteListKind.NUMBERED) {
        updated = updated.renumberFollowing(updated.endOfLine(newCursor), marker.number() + 2)
    }
    return TextFieldValue(updated, TextRange(newCursor))
}
