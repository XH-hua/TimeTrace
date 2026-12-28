package com.timetrace.feature.note

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteTextListTest {

    @Test fun transformsOnlySelectedLinesAndPreservesReverseSelection() {
        val before = TextFieldValue("首行\n苹果\n梨\n末行", TextRange(8, 3))
        val after = before.changeNoteList(NoteListKind.BULLET)
        assertEquals("首行\n• 苹果\n• 梨\n末行", after.text)
        assertTrue(after.selection.reversed)
        assertEquals("首行\n苹果\n梨\n末行", after.changeNoteList(NoteListKind.BULLET).text)
    }

    @Test fun selectionEndingAtNextLineStartDoesNotIncludeNextLine() {
        val value = TextFieldValue("甲\n乙", TextRange(0, 2))
        assertEquals("☐ 甲\n乙", value.changeNoteList(NoteListKind.CHECKLIST).text)
    }

    @Test fun existingChecklistCanBeToggledWithoutTouchingNeighbourParagraph() {
        val value = TextFieldValue("前文\n☐ 苹果\n后文", TextRange(6))
        assertTrue(value.canToggleChecklist())
        val after = value.toggleChecklist()
        assertEquals("前文\n☑ 苹果\n后文", after.text)
        assertEquals(value.selection, after.selection)
        assertEquals(value, after.toggleChecklist())
    }

    @Test fun convertsListTypeAndCancelsWithoutChangingText() {
        val value = TextFieldValue("☑ 苹果\n• 梨", TextRange(0, 8))
        val after = value.changeNoteList(NoteListKind.NUMBERED)
        assertEquals("1. 苹果\n2. 梨", after.text)
        assertEquals("苹果\n梨", after.changeNoteList(null).text)
    }

    @Test fun explicitInsertionIntoNumberedRunRenumbersOnlyAdjacentItems() {
        val before = TextFieldValue("1. 甲\n2. 乙\n普通段落\n6. 不动", TextRange(4))
        val typed = TextFieldValue(before.text.replaceRange(4, 4, "\n"), TextRange(5))
        val after = continueNoteList(before, typed)
        assertEquals("1. 甲\n2. \n3. 乙\n普通段落\n6. 不动", after.text)
        assertEquals(TextRange(8), after.selection)
    }

    @Test fun enterContinuesChecklistUncheckedAndEmptyItemExits() {
        val before = TextFieldValue("☑ 买牛奶", TextRange(5))
        val typed = TextFieldValue("☑ 买牛奶\n", TextRange(6))
        val continued = continueNoteList(before, typed)
        assertEquals("☑ 买牛奶\n☐ ", continued.text)
        val after = continueNoteList(continued, TextFieldValue(continued.text + "\n", TextRange(9)))
        assertEquals("☑ 买牛奶\n", after.text)
        assertEquals(TextRange(6), after.selection)
    }

    @Test fun normalTextAndImeCompositionAreNotRewritten() {
        val before = TextFieldValue("普通段落", TextRange(4))
        val after = TextFieldValue("普通段落\n", TextRange(5))
        assertEquals(after, continueNoteList(before, after))
        val composing = TextFieldValue("• z", TextRange(3), TextRange(2, 3))
        assertEquals(composing, composing.changeNoteList(NoteListKind.CHECKLIST))
        assertEquals(composing, composing.insertNoteText("12:00"))
    }

    @Test fun ordinaryTypingAndDifferentTextWithANewlineAreNotListContinuation() {
        val prefix = "1. 前文"
        val text = prefix + "\n" + "长文".repeat(50_000)
        val before = TextFieldValue(text, TextRange(prefix.length))
        val typed = before.insertNoteText("字")
        assertSame(typed, continueNoteList(before, typed))
        val mixed = before.insertNoteText("\n").let { it.copy(text = it.text.replaceFirst("长", "另")) }
        assertSame(mixed, continueNoteList(before, mixed))
    }

    @Test fun dateInsertionAndListActionUseUndoableTextValue() {
        val history = NoteEditHistory("", "苹果")
        history.updateBody(TextFieldValue("苹果", TextRange(2)))
        history.breakGroup()
        history.updateBody(history.fields.body.changeNoteList(NoteListKind.BULLET))
        history.breakGroup()
        assertEquals("• 苹果", history.fields.body.text)
        history.undo()
        assertEquals("苹果", history.fields.body.text)
        history.redo()
        assertEquals("• 苹果", history.fields.body.text)
        assertEquals("• 苹果 12:00", history.fields.body.insertNoteText(" 12:00").text)
    }
}
