package com.timetrace.feature.note

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.*
import org.junit.Test

class BlockHistoryTest {
    private fun atEnd(text: String) = TextFieldValue(text, TextRange(text.length))

    @Test fun batchToolsEachUndoInOneStepIncludingReversedSelection() {
        val text = "前\n甲\n乙\n后"
        for (action in listOf<BlockDoc.() -> BlockDoc>(
            { uncheckAll() }, { clearCheckedItems() }, { insertText("12:30") },
            { toggleList(ListKind.ORDERED) }, { toggleHeading() }, { toggleQuote() }
        )) {
            val history = NoteEditHistory("题", "$text\n- [x] a\n- [x] b")
            history.updateBody(TextFieldValue(text, TextRange(6, 2)))
            val before = history.fields
            history.transform(action)
            assertNotEquals(before.source, history.fields.source)
            history.undo()
            assertEquals(before, history.fields)
            assertFalse(history.canUndo)
        }
    }

    @Test fun structuralEditsRestoreExactBlocksAndCursor() {
        val history = NoteEditHistory("", "1. a\n2. b\n3. c")
        history.selectBlock(1)
        val original = history.fields
        history.transform { toggleList(ListKind.CHECK) }
        val middle = history.fields
        assertEquals("1. a\n- [ ] b\n1. c", middle.source)
        history.transform { toggleCheck(1) }
        history.transform { enter() }
        val last = history.fields
        assertEquals("1. a\n- [x] \n- [ ] b\n1. c", last.source)
        history.undo()
        history.undo()
        assertEquals(middle, history.fields)
        history.undo()
        assertEquals(original, history.fields)
        assertFalse(history.canUndo)
        repeat(3) { history.redo() }
        assertEquals(last, history.fields)
    }

    @Test fun deletionMergeAndDividerAreEachAtomic() {
        val history = NoteEditHistory("", "a\n- b")
        history.selectBlock(1)
        val states = mutableListOf(history.fields)
        for (action in listOf<BlockDoc.() -> BlockDoc>(
            { backspace() }, { backspace() }, { insertDivider() }, { backspace() }
        )) {
            history.transform(action)
            states.add(history.fields)
        }
        assertEquals(listOf("a\n- b", "a\nb", "ab", "ab\n---\n", "ab\n"), states.map { it.source })
        for (before in states.dropLast(1).asReversed()) {
            history.undo()
            assertEquals(before, history.fields)
        }
    }

    @Test fun composingPrefixDoesNotConvertUntilCommit() {
        val history = NoteEditHistory("", "")
        history.updateBody(atEnd("- ").copy(composition = TextRange(0, 2)))
        assertTrue(history.fields.doc.current is Paragraph)
        history.updateBody(atEnd("- "))
        assertTrue(history.fields.doc.current is BulletItem)
        history.undo()
        assertEquals("", history.fields.source)
        assertFalse(history.canUndo)
    }

    @Test fun rawSourceSurvivesSelectionTitleChangesAndUndo() {
        val source = "  * 旧\r\n42. 原"
        val history = NoteEditHistory("", source)
        history.selectBlock(1)
        history.updateBody(atEnd("原"))
        history.updateTitle(atEnd("题"))
        assertEquals(source, history.fields.source)
        history.transform { insertDivider() }
        history.undo()
        assertEquals(source, history.fields.source)
        assertEquals("题", history.fields.title.text)
    }

    @Test fun groupingStopsAcrossBlocksAndAtStructure() {
        val history = NoteEditHistory("", "- \n- ") { 0 }
        history.updateBody(atEnd("a"))
        history.updateBody(atEnd("ab"))
        history.selectBlock(1)
        history.updateBody(atEnd("x"))
        history.transform { enter() }
        history.updateBody(atEnd("y"))
        for (source in listOf("- ab\n- x\n- ", "- ab\n- x", "- ab\n- ", "- \n- ")) {
            history.undo()
            assertEquals(source, history.fields.source)
        }
        assertFalse(history.canUndo)
        history.updateBody(atEnd("z"))
        assertFalse(history.canRedo)
    }

    @Test fun compositionThenStructuralEditMakesTwoSteps() {
        val history = NoteEditHistory("", "- [ ] x\n- ")
        history.selectBlock(1)
        history.updateBody(atEnd("pin").copy(composition = TextRange(0, 3)))
        history.updateBody(atEnd("拼").copy(composition = TextRange(0, 1)))
        history.transform { toggleCheck(0) }
        assertEquals("- [x] x\n- 拼", history.fields.source)
        history.undo()
        assertEquals("- [ ] x\n- 拼", history.fields.source)
        history.undo()
        assertFalse(history.canUndo)
        assertEquals("- [ ] x\n- ", history.fields.source)
    }

    @Test fun limitedToLastHundredSteps() {
        val history = NoteEditHistory("", "- [ ] ")
        repeat(120) { history.transform { toggleCheck(0) } }
        repeat(100) { history.undo() }
        assertFalse(history.canUndo)
        assertTrue(history.canRedo)
        assertFalse(NoteEditHistory("", history.fields.source).canUndo)
    }

    @Test fun composingOnDividerKeepsFollowingParagraphExactlyOnce() {
        val history = NoteEditHistory("", "---\n已有")
        history.updateBody(atEnd("z").copy(composition = TextRange(0, 1)))
        history.updateBody(TextFieldValue("中已有", TextRange(1), TextRange(0, 1)))
        history.finishComposition()
        assertEquals("---\n中已有", history.fields.source)
        assertEquals(1, history.fields.doc.end)
        history.undo()
        assertEquals("---\n已有", history.fields.source)
        assertTrue(history.fields.doc.current is Divider)
        assertFalse(history.canUndo)
    }

    @Test fun dividerSettlesOnLeavingLineOrFinishing() {
        val history = NoteEditHistory("", "前\n--\n后")
        history.updateBody(TextFieldValue("前\n--\n后", TextRange(4)))
        history.updateBody(TextFieldValue("前\n---\n后", TextRange(5)))
        history.updateBody(TextFieldValue("前\n---\n后", TextRange(7)))
        assertTrue(history.fields.doc.blocks[1] is Divider)
        assertEquals("后", history.fields.body.text)
        assertEquals(1, history.fields.doc.end)
        val last = NoteEditHistory("", "")
        for (length in 1..3) last.updateBody(atEnd("-".repeat(length)))
        last.finishEditing()
        assertTrue(last.fields.doc.current is Divider)
        assertEquals("---", last.fields.source)
    }

    @Test fun leavingPendingDividerKeepsDestinationBlock() {
        val history = NoteEditHistory("", "前\n--\n- 后")
        history.updateBody(atEnd("前\n--"))
        history.updateBody(atEnd("前\n---"))
        history.selectBlock(1)
        assertTrue(history.fields.doc.blocks[1] is Divider)
        assertEquals("后", history.fields.body.text)
        assertEquals(2, history.fields.doc.index)
    }
}
