package com.timetrace.feature.note

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue

internal class NoteEditHistory(
    title: String,
    body: String,
    private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    data class Fields(val title: TextFieldValue, val body: TextFieldValue) {
        fun committed() = Fields(title.copy(composition = null), body.copy(composition = null))
    }

    private enum class Field { TITLE, BODY }
    private enum class Edit { INSERT, BACKSPACE, DELETE }
    private data class Group(val field: Field, val edit: Edit, val lastAt: Long)

    var fields by mutableStateOf(Fields(TextFieldValue(title), TextFieldValue(body)))
        private set
    private val undo = ArrayDeque<Fields>()
    private val redo = ArrayDeque<Fields>()
    private var compositionStart: Fields? = null
    private var group: Group? = null
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    fun updateTitle(value: TextFieldValue) = update(Field.TITLE, value)
    fun updateBody(value: TextFieldValue) = update(Field.BODY, value)

    fun breakGroup() {
        group = null
    }

    private fun update(field: Field, value: TextFieldValue) {
        val next = when (field) {
            Field.TITLE -> fields.copy(title = value)
            Field.BODY -> fields.copy(body = value)
        }
        val composing = next.title.composition != null || next.body.composition != null
        val composition = compositionStart
        val before = composition ?: fields.committed()
        if (composing) {
            compositionStart = before
            breakGroup()
        } else {
            compositionStart = null
            val oldValue = if (field == Field.TITLE) before.title else before.body
            if (before.title.text != next.title.text || before.body.text != next.body.text) {
                val edit = if (composition == null) simpleEdit(oldValue, value) else null
                val now = nowMillis()
                val previous = group
                val joins = edit != null && previous?.field == field && previous.edit == edit &&
                    now - previous.lastAt in 0 until GROUP_GAP_MS
                if (!joins) pushUndo(before)
                redo.clear()
                group = edit?.let { Group(field, it, now) }
            } else if (composition != null || oldValue.selection != value.selection) {
                breakGroup()
            }
        }
        fields = next
        refreshActions()
    }

    private fun simpleEdit(before: TextFieldValue, after: TextFieldValue): Edit? {
        if (!before.selection.collapsed || !after.selection.collapsed) return null
        val cursor = before.selection.start
        val end = after.selection.start
        val oldText = before.text
        val newText = after.text
        val delta = newText.length - oldText.length
        val start = minOf(cursor, end)
        val edit = when {
            delta == 1 && end == cursor + 1 && newText[cursor] !in "\r\n" -> Edit.INSERT
            delta == -1 && end == cursor - 1 && oldText[end] !in "\r\n" -> Edit.BACKSPACE
            delta == -1 && end == cursor && cursor < oldText.length &&
                oldText[cursor] !in "\r\n" -> Edit.DELETE
            else -> return null
        }
        val oldTail = start + if (delta < 0) 1 else 0
        val newTail = start + if (delta > 0) 1 else 0
        return edit.takeIf {
            oldText.regionMatches(0, newText, 0, start) &&
                oldText.regionMatches(oldTail, newText, newTail, oldText.length - oldTail)
        }
    }

    fun finishComposition() {
        val committed = compositionStart ?: return
        fields = committed
        compositionStart = null
        breakGroup()
        refreshActions()
    }

    fun undo() {
        breakGroup()
        val composing = compositionStart
        if (composing != null) {
            fields = composing
            compositionStart = null
        } else {
            val previous = undo.removeLastOrNull() ?: return
            redo.addLast(fields.committed())
            fields = previous
        }
        refreshActions()
    }

    fun redo() {
        if (compositionStart != null) return
        val next = redo.removeLastOrNull() ?: return
        breakGroup()
        pushUndo(fields.committed())
        fields = next
        refreshActions()
    }

    private fun pushUndo(before: Fields) {
        if (undo.size == 100) undo.removeFirst()
        undo.addLast(before)
    }

    private fun refreshActions() {
        canUndo = undo.isNotEmpty() || compositionStart != null
        canRedo = redo.isNotEmpty() && compositionStart == null
    }

    private companion object {
        const val GROUP_GAP_MS = 400L
    }
}
