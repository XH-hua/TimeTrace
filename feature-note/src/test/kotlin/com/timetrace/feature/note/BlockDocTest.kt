package com.timetrace.feature.note

import org.junit.Assert.*
import org.junit.Test

class BlockDocTest {
    private fun doc(text: String) = BlockDoc.parse(text)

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
