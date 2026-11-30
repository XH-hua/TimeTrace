package com.timetrace.core.data.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The pinyin path exists because SQL `LIKE` cannot find `hyjl` in 「会议记录」. These tests
 * pin the two strings a query is matched against (initials and full readings) plus the
 * cases that used to be easy to get wrong: polyphones, ü typed as v/u, and punctuation.
 */
class PinyinTest {

    @Test
    fun initialsMatchAChineseTitle() {
        assertTrue(Pinyin.text("会议记录").matches("hyjl"))
    }

    @Test
    fun fullReadingsMatchAChineseTitle() {
        assertTrue(Pinyin.text("会议记录").matches("huiyi"))
        assertTrue(Pinyin.text("会议记录").matches("huiyijilu"))
    }

    @Test
    fun everyReadingOfAPolyphoneCanMatch() {
        val chongqing = Pinyin.text("重庆")
        assertTrue(chongqing.matches("cq"))
        assertTrue(chongqing.matches("chongqing"))
        // The old per-character table would have kept only the common zhong4 reading.
        assertTrue(chongqing.matches("zhongqing"))
    }

    @Test
    fun umlautIsTypableAsBothVAndU() {
        val green = Pinyin.text("绿色")
        assertTrue(green.matches("lvse"))
        assertTrue(green.matches("luse"))
    }

    @Test
    fun punctuationAndSpacesDoNotBreakTheMatch() {
        assertTrue(Pinyin.text("会议，记录").matches("hyjl"))
        assertTrue(Pinyin.text("会议 记录").matches("huiyijilu"))
    }

    @Test
    fun asciiLettersSurviveTheConversion() {
        val mixed = Pinyin.text("Release 会议")
        assertTrue(mixed.matches("release"))
        assertTrue(mixed.matches("hy"))
    }

    @Test
    fun textWithoutPinyinDoesNotInventAMatch() {
        assertFalse(Pinyin.text("12345").matches("abc"))
        assertFalse(Pinyin.text("会议记录").matches("xyz"))
        assertTrue(Pinyin.text("").matches("hy").not())
    }

    @Test
    fun unknownHanziFallsBackToLiteralMatchingOnly() {
        // 龘 (U+9F98) is outside GB2312, so the table has no entry for it; the class must
        // not fail or invent a reading for it. Literal search handles such titles.
        val text = Pinyin.text("龘文")
        assertFalse(text.matches("dw"))
        assertTrue(text.matches("wen"))
    }
}
