package com.timetrace.feature.note

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NoteEditHistoryTest {
    @Test
    fun compositionBecomesOneUndoStepAndRestoresSelection() {
        val history = NoteEditHistory("", "早")
        history.updateBody(TextFieldValue("早", selection = TextRange(1)))
        history.updateBody(TextFieldValue("早s", TextRange(2), TextRange(1, 2)))
        history.updateBody(TextFieldValue("早shang", TextRange(6), TextRange(1, 6)))
        history.updateBody(TextFieldValue("早上", TextRange(2)))
        history.undo()
        assertEquals(TextFieldValue("早", selection = TextRange(1)), history.fields.body)
        assertFalse(history.canUndo)
        history.redo()
        assertEquals("早上", history.fields.body.text)
    }

    @Test
    fun undoMovesBetweenFieldsAndNewEditClearsRedo() {
        val history = NoteEditHistory("", "")
        history.updateBody(TextFieldValue("正文"))
        history.updateTitle(TextFieldValue("标题"))
        history.undo()
        assertEquals("", history.fields.title.text)
        assertEquals("正文", history.fields.body.text)
        history.updateTitle(TextFieldValue("新标题"))
        assertFalse(history.canRedo)
    }

    @Test
    fun continuousTypingGroupsUntilPauseOrCaretMove() {
        var clock = 0L
        val history = NoteEditHistory("", "") { clock }
        history.updateBody(atEnd("a"))
        clock += 100
        history.updateBody(atEnd("ab"))
        clock += 400
        history.updateBody(atEnd("abc"))
        history.updateBody(TextFieldValue("abc", TextRange(1)))
        history.updateBody(TextFieldValue("aXbc", TextRange(2)))
        history.undo()
        assertEquals(TextRange(1), history.fields.body.selection)
        history.undo()
        assertEquals("ab", history.fields.body.text)
        history.undo()
        assertEquals("", history.fields.body.text)
    }

    @Test
    fun bulkDeletionIsOneStepAcrossReadingAndNewPageStartsClean() {
        val original = "Beginning paragraph Ending"
        val history = NoteEditHistory("Heading", original)
        history.updateBody(TextFieldValue(original, TextRange(10, 20)))
        history.updateBody(TextFieldValue("Beginning Ending", TextRange(10)))
        history.breakGroup()
        history.undo()
        assertEquals(TextFieldValue(original, TextRange(10, 20)), history.fields.body)
        history.redo()
        assertEquals("Beginning Ending", history.fields.body.text)
        history.undo()
        history.updateBody(TextFieldValue("Beginning new Ending", TextRange(13)))
        assertFalse(history.canRedo)
        val reopened = NoteEditHistory(history.fields.title.text, history.fields.body.text)
        assertFalse(reopened.canUndo)
    }

    @Test
    fun pasteAndNewlineEachKeepTheirOwnUndoStep() {
        val history = NoteEditHistory("", "")
        history.updateBody(atEnd("a"))
        history.updateBody(atEnd("apasted"))
        history.updateBody(atEnd("apasted\n"))
        history.updateBody(atEnd("apasted\nb"))
        history.undo()
        assertEquals("apasted\n", history.fields.body.text)
        history.undo()
        assertEquals("apasted", history.fields.body.text)
        history.undo()
        assertEquals("a", history.fields.body.text)
    }

    @Test
    fun undoWhileComposingDiscardsUncommittedPhonetics() {
        val history = NoteEditHistory("", "")
        history.updateBody(atEnd("早"))
        history.updateBody(TextFieldValue("早sh", TextRange(3), TextRange(1, 3)))
        history.undo()
        assertEquals("早", history.fields.body.text)
        assertFalse(history.canRedo)
        history.undo()
        assertEquals("", history.fields.body.text)
        history.redo()
        assertEquals("早", history.fields.body.text)
    }

    private fun atEnd(text: String) = TextFieldValue(text, TextRange(text.length))
}
