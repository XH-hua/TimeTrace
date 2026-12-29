package com.timetrace.feature.note

import org.junit.Assert.*
import org.junit.Test

class BlockDocTest {
    private fun doc(text: String) = BlockDoc.parse(text)

    @Test fun headingsNormalizeAndQuotesRequireSpaces() {
        val plain = "#标签\n#1\n####### 过长\n>原文"
        assertEquals(Paragraph(0, plain), doc(plain).blocks.single())
        for (level in 1..6) {
            val body = doc("#".repeat(level) + " 主题\n> 甲2")
            assertEquals(listOf(HeadingItem(0, "主题"), QuoteItem(1, "甲2")), body.blocks)
            assertEquals("## 主题\n> 甲2", body.markdown())
            assertEquals(4, body.visibleCharCount(""))
        }
    }

    @Test fun headingAndQuotePrefixesConvertOnCommittedSpaceOnly() {
        for (prefix in listOf("# ", "## ", "> ")) {
            val marker = if (prefix == "> ") "> " else "## "
            val before = doc("前\n后").focus(0, 2)
            val partial = before.input("前\n" + prefix.dropLast(1) + "后", 1 + prefix.length)
            val text = "前\n" + prefix + "后"
            val caret = 2 + prefix.length
            assertTrue(partial.input(text, caret, composing = true).current is Paragraph)
            val body = partial.input(text, caret)
            assertEquals("前\n" + marker + "后", body.markdown())
            assertEquals(body.focus(1, 0), body)
            assertEquals("后", body.current.text)
            assertEquals(marker, doc("").input(prefix, prefix.length).markdown())
        }
    }

    @Test fun headingEnterKeepsNewLineBeforeExistingProseAndFocusAtItsStart() {
        val middle = doc("## 甲乙\n正文").focus(0, 1).enter()
        assertEquals(listOf(HeadingItem(0, "甲"), Paragraph(2, "乙\n正文")), middle.blocks)
        assertEquals(middle.focus(1, 0), middle)
        val end = doc("## 甲\n正文").focus(0, 1).input("甲\n", 2)
        assertEquals("## 甲\n\n正文", end.markdown())
        assertEquals(Paragraph(2, "\n正文"), end.current)
        assertEquals(end.focus(1, 0), end)
        assertEquals("## 甲\n新\n正文", end.insertText("新").markdown())
        val last = doc("## 甲").focus(0, 1).enter()
        assertEquals(Paragraph(1, ""), last.current)
        assertEquals(last.focus(1, 0), last)
    }

    @Test fun quoteEnterContinuesAndEmptyPrefixedLinesExitIntoProse() {
        val split = doc("> 甲乙").focus(0, 1).enter()
        assertEquals(listOf(QuoteItem(0, "甲"), QuoteItem(1, "乙")), split.blocks)
        assertEquals(split.focus(1, 0), split)
        assertEquals("> 甲\n> ", doc("> 甲").focus(0, 1).enter().markdown())
        for (marker in listOf("## ", "> ")) {
            val exited = doc("前\n" + marker + "\n后").focus(1, 0).enter()
            assertEquals("前\n\n后", exited.blocks.single().text)
            assertEquals(exited.focus(0, 2), exited)
        }
    }

    @Test fun headingAndQuoteBackspaceStripBeforeJoining() {
        for (marker in listOf("## ", "> ")) {
            val stripped = doc("前\n" + marker + "后").focus(1, 0).backspace()
            assertEquals(listOf(Paragraph(0, "前"), Paragraph(1, "后")), stripped.blocks)
            assertEquals(stripped.focus(1, 0), stripped)
            assertEquals(doc("前后").focus(0, 1), stripped.backspace())
        }
    }

    @Test fun switchingHeadingQuoteAndListKeepsInlineCaret() {
        val plain = doc("前\n甲乙\n后").focus(0, 3)
        val heading = plain.toggleHeading()
        val quote = heading.toggleQuote()
        assertEquals("前\n## 甲乙\n后", heading.markdown())
        assertEquals("前\n> 甲乙\n后", quote.markdown())
        assertEquals(heading, quote.toggleHeading())
        for (body in listOf(heading, quote)) {
            assertEquals(body.focus(1, 1), body)
            val list = body.toggleList(ListKind.CHECK)
            assertEquals("前\n- [ ] 甲乙\n后", list.markdown())
            assertEquals(list.focus(1, 1), list)
            assertEquals(heading, list.toggleHeading())
            assertEquals(quote, list.toggleQuote())
        }
        for (restored in listOf(heading.toggleHeading(), quote.toggleQuote())) {
            assertEquals(plain.markdown(), restored.blocks.single().text)
            assertEquals(restored.focus(0, 3), restored)
        }
        assertEquals("---\n## ", doc("---").toggleHeading().markdown())
        assertEquals("---\n> 后", doc("---\n后").toggleQuote().markdown())
    }

    @Test fun multilineHeadingAndQuoteSelectionSkipsEmptyLines() {
        val selected = doc("前\n甲乙\n\n丙丁\n后").focus(0, 9, 3)
        val heading = selected.toggleHeading()
        val quote = selected.toggleQuote()
        assertEquals("前\n## 甲乙\n\n## 丙丁\n后", heading.markdown())
        assertEquals("前\n> 甲乙\n\n> 丙丁\n后", quote.markdown())
        for (body in listOf(heading, quote)) {
            assertEquals(body.focus(3, 2), body)
            assertEquals("丙丁", body.current.text)
        }
    }

    @Test fun multilinePasteKeepsFirstStyleAndParsesFollowingBlocks() {
        for (marker in listOf("## ", "> ")) {
            val text = "甲\n# 乙\n> 丙"
            val pasted = doc(marker + "甲").focus(0, 1).input(text, text.length)
            assertEquals(marker + "甲\n## 乙\n> 丙", pasted.markdown())
            assertEquals(pasted.focus(2, 1), pasted)
        }
    }

    @Test fun headingAndQuoteOffsetsUseOriginalPrefixWidths() {
        val raw = "前\r\n  ###### 标题\r\n\t> 引文\r\n# 末"
        val body = doc(raw)
        for ((i, text) in listOf("前", "标题", "引文", "末").withIndex()) {
            for (local in 0..text.length) {
                val offset = raw.indexOf(text) + local
                val focused = body.focus(i, local)
                assertEquals(offset, focused.sourceOffset(raw))
                assertEquals(focused, body.atSource(raw, offset))
            }
        }
        assertEquals(body.focus(1, 0), body.atSource(raw, raw.indexOf('#')))
    }

    @Test fun multilineSelectionUsesWholeLinesAndKeepsBlankRuns() {
        val text = "前\n甲乙\n丙\n\n\n丁戊\n后"
        for ((kind, marker) in listOf(ListKind.CHECK to "- [ ] ", ListKind.BULLET to "- ", ListKind.ORDERED to "1. ")) {
            val second = if (kind == ListKind.ORDERED) "2. " else marker
            val body = doc(text).focus(0, text.indexOf('戊'), text.indexOf('乙')).toggleList(kind)
            assertEquals("前\n${marker}甲乙\n${second}丙\n\n\n${marker}丁戊\n后", body.markdown())
            assertEquals("\n", (body.blocks[3] as Paragraph).text)
            assertEquals(body.blocks.size, body.blocks.distinctBy { it.id }.size)
            assertEquals("丁戊", body.current.text)
            assertEquals(body.focus(4, 2), body)
        }
    }

    @Test fun exclusiveSelectionEndDoesNotIncludeFollowingLine() {
        val body = doc("甲\n乙\n丙")
        assertEquals("1. 甲\n2. 乙\n丙", body.focus(0, 0, 4).toggleList(ListKind.ORDERED).markdown())
        assertEquals("- 甲\n乙\n丙", body.focus(0, 0, 2).toggleList(ListKind.BULLET).markdown())
        val blank = doc("\n\n末").focus(0, 0, 2)
        assertSame(blank, blank.toggleList(ListKind.CHECK))
        val leading = doc("\n甲\n\n末").focus(0, 0, 4).toggleList(ListKind.BULLET)
        assertEquals("\n- 甲\n\n末", leading.markdown())
        assertEquals(leading.focus(1, 1), leading)
    }

    @Test fun insertTextReplacesSelectionLiterallyAndKeepsListState() {
        val plain = doc("前后").focus(0, 1).insertText("12:30")
        assertEquals("前12:30后", plain.markdown())
        assertEquals(plain.focus(0, 6), plain)
        assertEquals("前今后", plain.focus(0, 6, 1).insertText("今").markdown())
        assertTrue(doc("").insertText("1. ").current is Paragraph)
        val item = doc("- [x] ab").focus(0, 1).insertText("日期")
        assertEquals("- [x] a日期b", item.markdown())
        assertEquals(item.focus(0, 3), item)
        val divider = doc("---")
        assertSame(divider, divider.insertText(""))
        assertEquals("---\n今", divider.insertText("今").markdown())
        assertEquals("---\n今后", doc("---\n后").insertText("今").markdown())
    }

    @Test fun uncheckPreservesIdsAndSelectionAndSkipsNoOps() {
        val body = doc("- [x] a\n- [ ] bc\n- [x] d").focus(1, 2, 1)
        assertTrue(body.hasCheckedItems())
        val reset = body.uncheckAll()
        assertEquals(body.toggleCheck(0).toggleCheck(2), reset)
        assertTrue(reset.hasCheckItems())
        assertFalse(reset.hasCheckedItems())
        assertSame(reset, reset.uncheckAll())
        assertSame(reset, reset.clearCheckedItems())
    }

    @Test fun clearingCheckedJoinsProsePreservesSelectionAndRenumbers() {
        val body = doc("前\n- [x] a\n后段\n1. 甲\n- [x] b\n1. 乙\n- [ ] c")
        val cleared = body.focus(2, 2, 1).clearCheckedItems()
        assertEquals("前\n后段\n1. 甲\n2. 乙\n- [ ] c", cleared.markdown())
        assertEquals(cleared.focus(0, 4, 3), cleared)
        assertEquals(4, cleared.blocks.size)
        val removed = doc("- 未删\n- [x] 删除").focus(1, 2).clearCheckedItems()
        assertEquals(removed.focus(0, 0), removed)
        val empty = doc("- [x] a\n- [x] b").clearCheckedItems()
        assertEquals(BlockDoc(listOf(Paragraph(2, ""))), empty)
        assertFalse(empty.hasCheckItems())
    }

    @Test fun visibleCountOnlyIncludesLettersAndDigitsFromTitleAndText() {
        assertEquals(6, doc("- [x] 甲\n1. A2\n---\n- 乙！").visibleCharCount("题 3。"))
    }

    @Test fun emptyAndPlainLinesRemainOneField() {
        for (text in listOf("", "\n", "\n首\n\n末\n", "-x\n*字\n1.x\n---x\n- [xx]")) {
            val body = doc(text)
            assertEquals(text, body.markdown())
            if ("- [xx]" in text) assertEquals("[xx]", (body.blocks.last() as BulletItem).text)
            else assertEquals(text, (body.blocks.single() as Paragraph).text)
        }
    }

    @Test fun flattenAndCanonicalizeOnlyRecognizedLines() {
        val body = doc("前\n\n  - [X] 完成\n- [x]\n\t- [ ]\n * 无序\n- 再来\n  8. a\n999. b\n---\n3. c\n后\n")
        assertEquals("前\n\n- [x] 完成\n- [x] \n- [ ] \n- 无序\n- 再来\n1. a\n2. b\n---\n1. c\n后\n", body.markdown())
        assertEquals(body.blocks, doc(body.markdown()).blocks)
        assertEquals(11, body.blocks.map { it.id }.distinct().size)
    }

    @Test fun rawOffsetsIncludeOriginalIndentationNumbersAndCrLf() {
        val raw = "甲\r\n乙\r\n  99. abc\r\n---\r\n末"
        val body = doc(raw)
        val at = body.atSource(raw, raw.indexOf("b"))
        assertEquals(1, at.index)
        assertEquals(1, at.end)
        assertEquals(raw.indexOf("乙"), body.focus(0, 2).sourceOffset(raw))
        assertEquals(raw.indexOf("b"), at.sourceOffset(raw))
        assertEquals(0, body.atSource(raw, raw.indexOf("99")).start)
        assertTrue(body.atSource(raw, raw.indexOf("---")).current is Divider)
    }

    @Test fun toolbarSplitsOnlyActiveLineAndCanRejoin() {
        val plain = doc("上\n中间\n下").focus(0, 3)
        val checked = plain.toggleList(ListKind.CHECK)
        assertEquals("上\n- [ ] 中间\n下", checked.markdown())
        assertEquals(1, checked.start)
        val ordered = checked.toggleList(ListKind.ORDERED)
        assertEquals("上\n1. 中间\n下", ordered.markdown())
        val restored = ordered.toggleList(ListKind.ORDERED)
        assertEquals(plain.markdown(), restored.markdown())
        assertEquals(1, restored.blocks.size)
        assertEquals(3, restored.end)
    }

    @Test fun toggleEmptyLinesKeepsBlankNeighbors() {
        val body = doc("\n\n").focus(0, 1).toggleList(ListKind.BULLET)
        assertEquals("\n- \n", body.markdown())
        assertEquals("\n\n", body.toggleList(ListKind.BULLET).markdown())
    }

    @Test fun enterSplitsInMiddleAndResetsCheck() {
        val split = doc("- [x] ab").focus(0, 1).enter()
        assertEquals("- [x] a\n- [ ] b", split.markdown())
        assertEquals(1, split.index)
        assertEquals(0, split.end)
        assertEquals("- abc\n- ", doc("- abc").focus(0, 3).enter().markdown())
        assertEquals("- a\n- d", doc("- abcd").focus(0, 1, 3).enter().markdown())
    }

    @Test fun emptyEnterRestartsNumberingAndJoinsProse() {
        val body = doc("1. a\n2. \n3. b").focus(1, 0).enter()
        assertEquals("1. a\n\n1. b", body.markdown())
        val joined = doc("a\n- \nb").focus(1, 0).enter()
        assertEquals("a\n\nb", joined.blocks.single().text)
        assertEquals(2, joined.start)
    }

    @Test fun twoBackspacesFirstStripThenJoin() {
        val first = doc("前\n1. 后\n2. 末").focus(1, 0).backspace()
        assertEquals("前\n后\n1. 末", first.markdown())
        assertEquals(3, first.blocks.size)
        assertEquals(0, first.start)
        val second = first.backspace()
        assertEquals("前后\n1. 末", second.markdown())
        assertEquals(1, second.start)
        assertEquals("- [x] a后", doc("- [x] a\n后").focus(1, 0).backspace().markdown())
        assertEquals("后", doc("- 后").backspace().markdown())
    }

    @Test fun renumberAcrossTenAndRestartAtBreak() {
        val body = doc((1..10).joinToString("\n") { "9. $it" })
        val split = body.focus(8, 1).enter()
        assertEquals(10, (split.current as OrderedItem).number)
        assertEquals(0, split.start)
        assertEquals(11, (split.blocks.last() as OrderedItem).number)
        assertEquals(1, (split.backspace().blocks.last() as OrderedItem).number)
        assertEquals(10, (split.enter().backspace().blocks.last() as OrderedItem).number)
    }

    @Test fun insertDividerAfterCurrentLineAndReuseParagraph() {
        val body = doc("前段\n后段").focus(0, 1).insertDivider()
        assertEquals("前段\n---\n后段", body.markdown())
        assertEquals(2, body.index)
        assertEquals(0, body.start)
        assertEquals("前段\n后段", body.backspace().blocks.single().text)
        assertEquals("- a\n---\nb", doc("- a\nb").insertDivider().markdown())
        assertEquals("1. a\n---\n\n1. b", doc("1. a\n2. b").insertDivider().markdown())
    }

    @Test fun selectedDividerDeleteTypeAndEndTap() {
        assertEquals("", doc("---").backspace().markdown())
        assertEquals("a\nb", doc("a\n---\nb").focus(1, 0).backspace().blocks.single().text)
        assertEquals("---\n写后", doc("---\n后").input("写", 1).markdown())
        assertEquals("---\n写\n- 后", doc("---\n- 后").input("写", 1).markdown())
        assertEquals("---\n", doc("---").endOfBody().markdown())
        assertEquals(2, doc("- 最后").endOfBody().end)
    }

    @Test fun committedPrefixesAndStagedChecklist() {
        for ((typed, expected) in listOf("- " to "- ", "69. " to "1. ", "- [x] " to "- [x] ", "- [ ] " to "- [ ] ")) {
            val body = doc("前\n").input("前\n$typed", 2 + typed.length)
            assertEquals("前\n$expected", body.markdown())
            assertNotNull(body.current.kind)
            assertEquals(0, body.end)
        }
        val bullet = doc("").input("- ", 2)
        assertTrue((bullet.input("[x] ", 4).current as CheckItem).checked)
        assertEquals("文字- ", doc("文字").input("文字- ", 4).current.text)
        assertTrue(doc("").input("1. ", 3, composing = true).current is Paragraph)
    }

    @Test fun dividerOnEnterAndPaste() {
        val body = doc("前\n--").input("前\n---", 5)
        assertTrue(body.current is Paragraph)
        val line = body.enter()
        assertEquals("前\n---\n", line.markdown())
        assertTrue(line.blocks[1] is Divider)
        assertEquals(2, line.index)
        val paste = doc("").input("a\n- b\n---\n9. c", 14)
        assertEquals("a\n- b\n---\n1. c", paste.markdown())
        assertEquals(1, paste.end)
    }

    @Test fun togglePreservesSelectionOrderAndIdentity() {
        val body = doc("段\n- [ ] a\n- [x] b").focus(0, 1)
        val toggled = body.toggleCheck(1)
        assertEquals("段\n- [x] a\n- [x] b", toggled.markdown())
        assertEquals(body.blocks.map { it.id }, toggled.blocks.map { it.id })
        assertEquals(body, toggled.toggleCheck(1))
    }

    @Test fun multilineProseJoinsOnlyFirstLineToList() {
        val joined = doc("- [x] 头\n尾\n下行\n末行").focus(1, 0).backspace()
        assertEquals("头尾", joined.current.text)
        assertEquals(1, joined.start)
        assertEquals("下行\n末行", (joined.blocks.last() as Paragraph).text)
        assertEquals("- [x] 头尾\n下行\n末行", joined.markdown())
    }

    @Test fun pastingIntoListPreservesFirstMarkerAndParsesFollowingLines() {
        val body = doc("1. A\n2. B").focus(0, 1).input("A\n* x\n4. C", 10)
        assertEquals("1. A\n- x\n1. C\n2. B", body.markdown())
        assertEquals("C", body.current.text)
        assertEquals(1, body.end)
    }

    @Test fun composingAndReplacementNeverDropSurroundingText() {
        val doc = doc("abcd").focus(0, 1)
        assertEquals("x\nbcd", doc.input("x\nbcd", 2).markdown())
        assertEquals("a中bcd", doc.input("a中bcd", 2, composing = true).markdown())
        assertEquals("a\nbcd", doc.input("a\nbcd", 2).markdown())
    }

    @Test fun generatedDocumentsRoundTripEveryVisibleOffset() {
        val source = "引言\r\n第二行\r\n\t9. 开始\r\n - [X] 🐟\n---\n* 结尾\n\n"
        val doc = doc(source)
        doc.blocks.forEachIndexed { i, block ->
            for (offset in 0..block.text.length) {
                val at = doc.focus(i, offset)
                assertEquals(at, doc.atSource(source, at.sourceOffset(source)))
            }
        }
    }
}
