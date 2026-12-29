package com.timetrace.feature.note

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

internal class NoteEditHistory(
    title: String,
    body: String,
    private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    // body is the active field, source is the full, possibly noncanonical Markdown.
    data class Fields(
        val title: TextFieldValue,
        val source: String,
        val doc: BlockDoc = BlockDoc.parse(source),
        val inTitle: Boolean = false,
        val composition: TextRange? = null
    ) {
        val body get() = TextFieldValue(doc.current.text, TextRange(doc.start, doc.end), composition)
        fun committed() = copy(title = title.copy(composition = null), composition = null)
    }

    private enum class Edit { INSERT, BACKSPACE, DELETE }
    private data class Group(val field: Int?, val edit: Edit, val lastAt: Long)

    var fields by mutableStateOf(Fields(TextFieldValue(title), body))
        private set
    private val undo = ArrayDeque<Fields>()
    private val redo = ArrayDeque<Fields>()
    private var compositionStart: Fields? = null
    private var group: Group? = null
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    fun clear() {
        fields = Fields(TextFieldValue(), "")
        undo.clear()
        redo.clear()
        compositionStart = null
        group = null
        refreshActions()
    }

    fun breakGroup() {
        group = null
    }

    fun selectTitle() {
        if (fields.inTitle) return
        finishEditing()
        fields = fields.copy(inTitle = true)
    }

    fun selectBlock(index: Int) {
        if (!fields.inTitle && index == fields.doc.index) return
        val target = fields.doc.blocks.getOrNull(index)?.id ?: return
        finishEditing()
        val doc = fields.doc
        val destination = doc.blocks.indexOfFirst { it.id == target }
        fields = fields.copy(inTitle = false, doc = if (destination < 0 || destination == doc.index) doc
            else doc.focus(destination, 0))
    }

    fun updateTitle(value: TextFieldValue) {
        selectTitle()
        update(fields.copy(title = value), structural = false)
    }

    fun updateBody(value: TextFieldValue) {
        if (fields.inTitle) selectBlock(fields.doc.index)
        val base = compositionStart ?: fields
        // The first composing callback on a divider moves to the next field.
        // Subsequent callbacks already contain that paragraph's original suffix.
        val doc = if (base.doc.current is Divider && fields.doc.current is Paragraph)
            base.doc.belowDivider() else base.doc
        val next = if (value.text == doc.current.text) {
            val settled = if (value.selection.collapsed && value.composition == null)
                doc.settleDivider(value.selection.end) else doc
            if (settled !== doc) settled else doc.focus(doc.index, value.selection.start, value.selection.end)
        } else doc.input(value.text, value.selection.start, value.selection.end, value.composition != null)
        val structural = next.current.id != doc.current.id || next.current.kind != doc.current.kind ||
            next.blocks.size != doc.blocks.size || next.current.text != value.text
        val source = if (next.blocks === doc.blocks) base.source else next.markdown()
        update(base.copy(doc = next, source = source, composition = value.composition), structural)
    }

    fun transform(action: BlockDoc.() -> BlockDoc) {
        finishComposition()
        breakGroup()
        val next = fields.doc.action()
        val source = if (next.blocks === fields.doc.blocks) fields.source else next.markdown()
        update(fields.copy(doc = next, source = source), structural = true)
    }

    private fun update(next: Fields, structural: Boolean) {
        val composing = next.title.composition != null || next.composition != null
        val composition = compositionStart
        val before = composition ?: fields
        if (composing) {
            compositionStart = before
            breakGroup()
        } else {
            compositionStart = null
            val oldValue = if (next.inTitle) before.title else before.body
            val value = if (next.inTitle) next.title else next.body
            if (before.title.text != next.title.text || before.doc.blocks != next.doc.blocks) {
                val field = if (next.inTitle) null else next.doc.current.id
                val edit = if (!structural && composition == null) simpleEdit(oldValue, value) else null
                val now = nowMillis()
                val previous = group
                val joins = edit != null && previous != null && previous.field == field &&
                    previous.edit == edit && now - previous.lastAt in 0 until GROUP_GAP_MS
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
        if (compositionStart == null) return
        if (fields.inTitle) updateTitle(fields.title.copy(composition = null))
        else updateBody(fields.body.copy(composition = null))
    }

    fun finishEditing() {
        finishComposition()
        breakGroup()
        val settled = fields.doc.settleDivider()
        if (settled !== fields.doc) update(fields.copy(doc = settled), structural = true)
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
        const val GROUP_GAP_MS = 900L
    }
}
