package com.timetrace.feature.note

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteTextListTest {

    // ---------- 保留的回归意图（旧断言已按新规格替换） ----------

    @Test fun transformsOnlySelectedLinesAndPreservesReverseSelection() {
        val text = "首行\n苹果\n梨\n末行"
        val before = TextFieldValue(text, TextRange(text.length - 3, 3))
        val after = before.changeNoteList(NoteListKind.BULLET)
        assertEquals("首行\n- 苹果\n- 梨\n末行", after.text)
        assertTrue(after.selection.reversed)
        assertEquals(text, after.changeNoteList(NoteListKind.BULLET).text)
    }

    @Test fun selectionEndingAtNextLineStartDoesNotIncludeNextLine() {
        val value = TextFieldValue("甲\n乙", TextRange(0, 2))
        assertEquals("- [ ] 甲\n乙", value.changeNoteList(NoteListKind.CHECKLIST).text)
    }

    @Test fun existingChecklistCanBeToggledWithoutTouchingNeighbourParagraph() {
        val text = "前文\n- [ ] 苹果\n后文"
        val value = TextFieldValue(text, TextRange(text.indexOf("苹果")))
        assertTrue(value.canToggleChecklist())
        val after = value.toggleChecklist()
        assertEquals("前文\n- [x] 苹果\n后文", after.text)
        assertEquals(text, after.toggleChecklist().text)
    }

    @Test fun convertsListTypeAndCancelsWithoutChangingContent() {
        val text = "☑ 苹果\n• 梨"
        val value = TextFieldValue(text, TextRange(0, text.length))
        val after = value.changeNoteList(NoteListKind.NUMBERED)
        assertEquals("1. 苹果\n2. 梨", after.text)
        val cancelled = after.changeNoteList(null)
        assertEquals("苹果\n梨", cancelled.text)
    }

    @Test fun enterContinuesChecklistUncheckedAndEmptyItemExits() {
        val a = "- [x] 买牛奶"
        val before = TextFieldValue(a, TextRange(a.length))
        val typed = TextFieldValue(a + "\n", TextRange(a.length + 1))
        val continued = continueNoteList(before, typed)
        assertEquals("$a\n- [ ] ", continued.text)
        val t2 = continued.text + "\n"
        val after = continueNoteList(continued, TextFieldValue(t2, TextRange(t2.length)))
        assertEquals("$a\n", after.text)
        assertEquals(TextRange(a.length + 1), after.selection)
    }

    @Test fun normalTextAndImeCompositionAreNotRewritten() {
        val before = TextFieldValue("普通段落", TextRange(4))
        val after = TextFieldValue("普通段落\n", TextRange(5))
        assertEquals(after, continueNoteList(before, after))
        val composing = TextFieldValue("- z", TextRange(3), TextRange(2, 3))
        assertEquals(composing, composing.changeNoteList(NoteListKind.CHECKLIST))
        assertEquals(composing, composing.insertNoteText("12:00"))
        assertEquals(composing, applyNoteInput(composing, composing))
    }

    @Test fun ordinaryTypingAndDifferentTextWithANewlineAreNotListContinuation() {
        val prefix = "1. 前文"
        val text = prefix + "\n" + "长文".repeat(50_000)
        val before = TextFieldValue(text, TextRange(prefix.length))
        val typed = before.insertNoteText("字")
        assertSame(typed, continueNoteList(before, typed))
    }

    // ---------- 新规格 ----------

    @Test fun parseRecognizesNewAndLegacyMarkers() {
        val c = parseNoteLine("- [x] 事")
        assertEquals(NoteListKind.CHECKLIST, c.kind)
        assertTrue(c.checked)
        assertEquals(1, c.level)
        assertEquals(6, c.prefixLength)
        assertEquals(NoteListKind.CHECKLIST, parseNoteLine("☐ 事").kind)
        assertTrue(parseNoteLine("☑ 事").checked)
        assertEquals(NoteListKind.BULLET, parseNoteLine("• 事").kind)
        assertEquals(NoteListKind.BULLET, parseNoteLine("* 事").kind)
        assertEquals(NoteListKind.BULLET, parseNoteLine("+ 事").kind)
        assertEquals(NoteListKind.NUMBERED, parseNoteLine("1) 事").kind)
        assertNull(parseNoteLine("普通").kind)
    }

    @Test fun parseLevelAndPrefixIncludeIndent() {
        val sub = parseNoteLine("  - 子项")
        assertEquals(2, sub.level)
        assertEquals(4, sub.prefixLength)
        assertEquals(1, parseNoteLine("- 主项").level)
        assertTrue(parseNoteLine("---").divider)
        assertFalse(parseNoteLine("- 项").divider)
    }

    @Test fun toolbarNumberedRenumbersFromOneAndKeepsIndentLevels() {
        val text = "3. 甲\n  - 子\n9. 乙"
        val value = TextFieldValue(text, TextRange(0, text.length))
        val after = value.changeNoteList(NoteListKind.NUMBERED)
        assertEquals("1. 甲\n  1. 子\n2. 乙", after.text)
    }

    @Test fun toolbarBulletKeepsIndentAndCheckedStateOnConversion() {
        val text = "- [x] 甲\n  - [ ] 乙"
        val value = TextFieldValue(text, TextRange(0, text.length))
        val bullet = value.changeNoteList(NoteListKind.BULLET)
        assertEquals("- 甲\n  - 乙", bullet.text)
        val mixed = "- [x] 甲\n乙"
        val back = TextFieldValue(mixed, TextRange(0, mixed.length)).changeNoteList(NoteListKind.CHECKLIST)
        assertEquals("- [x] 甲\n- [ ] 乙", back.text)
        assertEquals("甲\n乙", back.changeNoteList(NoteListKind.CHECKLIST).text)
    }

    @Test fun batchConversionSkipsBlankLinesAndDividers() {
        val text = "甲\n\n---\n乙"
        val value = TextFieldValue(text, TextRange(0, text.length))
        val after = value.changeNoteList(NoteListKind.BULLET)
        assertEquals("- 甲\n\n---\n- 乙", after.text)
    }

    @Test fun indentIncreaseAddsTwoSpacesAndCapsAtLevelTwo() {
        val v = TextFieldValue("- 甲", TextRange(3))
        val once = v.indentNoteList(true)
        assertEquals("  - 甲", once.text)
        assertEquals("  - 甲", once.indentNoteList(true).text)
        assertEquals("- 甲", once.indentNoteList(false).text)
        assertEquals("- 甲", v.indentNoteList(false).text)
    }

    @Test fun sameKindSelectionCancelsNumberedList() {
        val text = "3. 甲\n  7. 子\n9. 乙"
        val value = TextFieldValue(text, TextRange(0, text.length))
        assertEquals("甲\n子\n乙", value.changeNoteList(NoteListKind.NUMBERED).text)
    }

    @Test fun parentIndentDoesNotMoveExistingChildren() {
        val text = "- 甲\n  - 子\n- 乙"
        val value = TextFieldValue(text, TextRange(text.indexOf("甲")))
        assertEquals("  - 甲\n  - 子\n- 乙", value.indentNoteList(true).text)
    }

    @Test fun deletingLastChildKeepsParentChecked() {
        val text = "- [x] 主\n  - [x] 子\n后文"
        val start = text.indexOf("  -")
        val end = text.indexOf("后文")
        val before = TextFieldValue(text, TextRange(start, end))
        val after = TextFieldValue(text.removeRange(start, end), TextRange(start))
        assertEquals("- [x] 主\n后文", applyNoteInput(before, after).text)
    }

    @Test fun orphanChecklistDoesNotAffectEarlierParent() {
        val text = "- [x] 主\n正文\n  - [ ] 孤儿"
        val value = TextFieldValue(text, TextRange(text.indexOf("孤儿")))
        assertEquals("- [x] 主\n正文\n  - [x] 孤儿", value.toggleChecklist().text)
    }

    @Test fun indentOnlyAffectsListLines() {
        val text = "正文\n- 项"
        val v = TextFieldValue(text, TextRange(0, text.length))
        assertEquals("正文\n  - 项", v.indentNoteList(true).text)
    }

    @Test fun indentRenumbersNumberedSubItemsFromOne() {
        val text = "1. 甲\n2. 乙\n3. 丙"
        val v = TextFieldValue(text, TextRange(text.indexOf("乙")))
        val after = v.indentNoteList(true)
        assertEquals("1. 甲\n  1. 乙\n2. 丙", after.text)
    }

    @Test fun parentChecklistFollowsChildrenOnToggle() {
        val text = "- [ ] 主\n  - [ ] 子一\n  - [ ] 子二"
        val v = TextFieldValue(text, TextRange(text.indexOf("子一")))
        val one = v.toggleChecklist()
        assertTrue(one.text.startsWith("- [ ] 主"))
        val two = one.copy(selection = TextRange(text.indexOf("子二"))).toggleChecklist()
        assertEquals("- [x] 主\n  - [x] 子一\n  - [x] 子二", two.text)
        val un = two.copy(selection = TextRange(text.indexOf("子一"))).toggleChecklist()
        assertTrue(un.text.startsWith("- [ ] 主"))
    }

    @Test fun togglingParentChecksAllChildren() {
        val text = "- [ ] 主\n  - [ ] 子一\n  - [ ] 子二"
        val after = TextFieldValue(text, TextRange(2)).toggleChecklistAt(2)
        assertEquals("- [x] 主\n  - [x] 子一\n  - [x] 子二", after.text)
    }

    @Test fun toggleChecklistAtAcceptsAnyOffsetInsideMarker() {
        val text = "- [ ] 事"
        for (offset in 0..5) {
            val after = TextFieldValue(text, TextRange(text.length)).toggleChecklistAt(offset)
            assertEquals("offset $offset", "- [x] 事", after.text)
        }
    }

    @Test fun checklistMarkerAtFindsMarkerOnlyInsidePrefix() {
        val text = "- [ ] 事\n普通"
        assertTrue(text.checklistMarkerAt(2) != null)
        assertNull(text.checklistMarkerAt(text.length))
    }

    @Test fun enterOnNumberedKeepsStyleAndRenumbers() {
        val a = "1. 甲"
        val before = TextFieldValue(a, TextRange(a.length))
        val typed = TextFieldValue(a + "\n", TextRange(a.length + 1))
        val after = applyNoteInput(before, typed)
        assertEquals("1. 甲\n2. ", after.text)
        assertEquals(TextRange(after.text.length), after.selection)
    }

    @Test fun enterKeepsHandTypedMarkdownBulletMarker() {
        val a = "* 甲"
        val before = TextFieldValue(a, TextRange(a.length))
        val typed = TextFieldValue(a + "\n", TextRange(a.length + 1))
        assertEquals("* 甲\n* ", applyNoteInput(before, typed).text)
    }

    @Test fun backspaceAtContentStartClearsPrefixInOneStep() {
        val text = "- 甲"
        val before = TextFieldValue(text, TextRange(2))
        val typed = TextFieldValue("-甲", TextRange(1))
        val after = applyNoteInput(before, typed)
        assertEquals("甲", after.text)
        assertEquals(TextRange(0), after.selection)
    }

    @Test fun backspaceAtIndentedChecklistStartClearsIndentAndPrefix() {
        val text = "  - [ ] 甲"
        val cursor = text.indexOf("甲")
        val before = TextFieldValue(text, TextRange(cursor))
        val typed = TextFieldValue(text.removeRange(cursor - 1, cursor), TextRange(cursor - 1))
        val after = applyNoteInput(before, typed)
        assertEquals("甲", after.text)
    }

    @Test fun insertDividerOnEmptyLineAndSelectionReplacement() {
        val v = TextFieldValue("甲\n", TextRange("甲\n".length))
        val after = v.insertNoteDivider()
        assertTrue(after.text.contains("---"))
        assertTrue(after.text.startsWith("甲\n"))
        assertTrue(after.selection.start >= after.text.indexOf("---") + 3 ||
            after.selection.start == after.text.length)
    }

    @Test fun typingOverSelectedDividerMovesToNewLine() {
        val text = "甲\n---\n乙"
        val start = text.indexOf("---")
        val before = TextFieldValue(text, TextRange(start, start + 3))
        val typed = TextFieldValue(text.replaceRange(start, start + 3, "字"), TextRange(start + 1))
        val after = applyNoteInput(before, typed)
        assertTrue(after.text.contains("---"))
        assertTrue(after.text.contains("字"))
        assertFalse(after.text.contains("---字"))
    }

    @Test fun backspaceDeletesWholeDividerLine() {
        val text = "甲\n---\n乙"
        val lineStart = text.indexOf("乙")
        val before = TextFieldValue(text, TextRange(lineStart))
        val typed = TextFieldValue(text.removeRange(lineStart - 1, lineStart), TextRange(lineStart - 1))
        val after = applyNoteInput(before, typed)
        assertFalse(after.text.contains("---"))
        assertTrue(after.text.contains("甲"))
        assertTrue(after.text.contains("乙"))
    }

    @Test fun noteListLevelsReportsCaretAndSelectionLevels() {
        val text = "- 主\n  - 子\n正文"
        assertEquals(setOf(1), TextFieldValue(text, TextRange(2)).noteListLevels())
        assertEquals(setOf(2), TextFieldValue(text, TextRange(text.indexOf("子"))).noteListLevels())
        assertEquals(setOf(1, 2), TextFieldValue(text, TextRange(0, text.length)).noteListLevels())
        assertEquals(emptySet<Int>(), TextFieldValue(text, TextRange(text.length)).noteListLevels())
    }

    @Test fun tabAndOverLimitIndentAreRecognizedWithoutRewritingRawText() {
        assertEquals(2, parseNoteLine("\t- 子").level)
        val text = "      - 子"
        val value = TextFieldValue(text, TextRange(text.length))
        assertEquals(2, parseNoteLine(text).level)
        assertEquals(text, value.indentNoteList(true).text)
    }

    @Test fun numberedParentSequenceSurvivesNonNumberedSubItems() {
        val text = "7. 主一\n  - 子\n- 主二"
        val offset = text.indexOf("主二")
        val after = TextFieldValue(text, TextRange(offset)).changeNoteList(NoteListKind.NUMBERED)
        assertEquals("1. 主一\n  - 子\n2. 主二", after.text)
        assertEquals(after.text.indexOf("主二"), after.selection.start)
    }

    @Test fun renumberingAcrossNineAndTenPreservesCaretInContent() {
        val text = (1..9).joinToString("\n") { "$it. 项$it" } + "\n- 最后一项"
        val cursor = text.indexOf("最后") + 1
        val value = TextFieldValue(text, TextRange(cursor))
        val after = value.changeNoteList(NoteListKind.NUMBERED)
        assertTrue(after.text.endsWith("10. 最后一项"))
        assertEquals(after.text.indexOf("最后") + 1, after.selection.start)
    }

    @Test fun addingUncheckedChildUnchecksParentAndUndoRestoresBoth() {
        val text = "- [x] 主\n  - [x] 子"
        val history = NoteEditHistory("", text)
        val before = TextFieldValue(text, TextRange(text.length))
        history.updateBody(before)
        val typed = TextFieldValue(text + "\n", TextRange(text.length + 1))
        val after = applyNoteInput(before, typed)
        assertEquals("- [ ] 主\n  - [x] 子\n  - [ ] ", after.text)
        history.breakGroup()
        history.updateBody(after)
        history.breakGroup()
        history.undo()
        assertEquals(text, history.fields.body.text)
    }

    @Test fun dateInsertionAndListActionUseUndoableTextValue() {
        val history = NoteEditHistory("", "苹果")
        history.updateBody(TextFieldValue("苹果", TextRange(2)))
        history.breakGroup()
        history.updateBody(history.fields.body.changeNoteList(NoteListKind.BULLET))
        history.breakGroup()
        assertEquals("- 苹果", history.fields.body.text)
        history.undo()
        assertEquals("苹果", history.fields.body.text)
        history.redo()
        assertEquals("- 苹果", history.fields.body.text)
        assertEquals("- 苹果 12:00", history.fields.body.insertNoteText(" 12:00").text)
    }
}
