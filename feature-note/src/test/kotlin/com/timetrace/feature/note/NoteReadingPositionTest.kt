package com.timetrace.feature.note

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteReadingPositionTest {
    @Test
    fun offsetFollowsAnUnchangedParagraphAcrossEarlierEdits() {
        val original = "第一段\n这是仍然可识别的段落\n结尾"
        val changed = "第一段改写了\n新增段落\n这是仍然可识别的段落\n结尾"
        val position = NoteReadingPosition.capture(original, original.indexOf("识别"))!!
        assertEquals(changed.indexOf("识别"), NoteReadingPosition.decode(position.encode())?.locate(changed))
        assertNull(position.locate("正文已全部替换"))
    }

    @Test
    fun repeatedParagraphUsesClosestOriginalIndexAndTiesAreUnreliable() {
        val note = "甲\n乙\n相同\n丙"
        val position = NoteReadingPosition.capture(note, note.indexOf("相同"))!!
        val duplicates = "甲\n相同\n相同\n相同"
        assertEquals(duplicates.indexOf("相同", 5), position.locate(duplicates))
        assertNull(position.locate("甲\n相同\n乙\n相同"))
    }

    @Test
    fun invalidStoredOffsetsAreIgnored() {
        assertNull(NoteReadingPosition.decode("1:-1:0"))
        assertNull(NoteReadingPosition.decode("1:0:x"))
        assertNull(NoteReadingPosition.capture("正文", 2))
    }
}
