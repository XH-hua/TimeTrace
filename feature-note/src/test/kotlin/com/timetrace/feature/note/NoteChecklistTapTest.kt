package com.timetrace.feature.note

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteChecklistTapTest {
    @Test fun exactGlyphBoundsRejectNearestOffsetOutsideCheckbox() {
        val text = "甲\n☐ 苹果\n乙"
        val bounds: (Int) -> Rect = { offset ->
            assertEquals(2, offset)
            Rect(4f, 20f, 24f, 40f)
        }
        assertEquals(2, checkboxMarkerHit(text, 3, Offset(19f, 25f), bounds))
        assertNull(checkboxMarkerHit(text, 3, Offset(35f, 25f), bounds))
        assertNull(checkboxMarkerHit(text, 3, Offset(10f, 45f), bounds))
    }

    @Test fun onlyLeadingChecklistMarkerCountsNotInlineSymbolOrBullet() {
        val text = "描述☐ 内容\n• ☑ 另一项\n☑ 完成"
        assertNull(text.checklistMarkerAt(3))
        assertNull(text.checklistMarkerAt(10))
        assertEquals(text.lastIndexOf('☑'), text.checklistMarkerAt(text.length))
        assertNull("☐无空格".checklistMarkerAt(1))
        assertNull("".checklistMarkerAt(0))
        assertNull(text.checklistMarkerAt(-1))
    }

    @Test fun tapThresholdRejectsDragAndLongPress() {
        val start = Offset(10f, 10f)
        assertTrue(checklistTapSampleIsShort(start, Offset(11f, 13f), 120, 12f, 500))
        assertFalse(checklistTapSampleIsShort(start, Offset(30f, 10f), 120, 12f, 500))
        assertFalse(checklistTapSampleIsShort(start, start, 500, 12f, 500))
    }

    @Test fun togglingByGlyphPreservesCaretAtOtherLineAndCanBeUndone() {
        val original = TextFieldValue("☐ 苹果\n普通段落", TextRange(8))
        val history = NoteEditHistory("", original.text)
        history.updateBody(original)
        history.breakGroup()
        val changed = original.toggleChecklistAt(0)
        assertEquals("☑ 苹果\n普通段落", changed.text)
        assertEquals(original.selection, changed.selection)
        assertEquals(original, changed.toggleChecklistAt(0))
        history.updateBody(changed)
        history.breakGroup()
        history.undo()
        assertEquals(original, history.fields.body)
        history.redo()
        assertEquals(changed, history.fields.body)
    }

    @Test fun compositionOrStaleMarkerRefusesMutation() {
        val composing = TextFieldValue("☐ z", TextRange(3), TextRange(2, 3))
        assertEquals(composing, composing.toggleChecklistAt(0))
        val moved = TextFieldValue("甲☐ 乙", TextRange(4))
        assertEquals(moved, moved.toggleChecklistAt(1))
    }

    @Test fun currentItemMenuUsesSameToggleAndPreservesSelection() {
        val value = TextFieldValue("☐ 甲\n• 乙", TextRange(2))
        assertTrue(value.canToggleChecklist())
        assertEquals(value.toggleChecklistAt(0), value.toggleChecklist())
        assertFalse(value.copy(selection = TextRange(value.text.length)).canToggleChecklist())
    }
}
