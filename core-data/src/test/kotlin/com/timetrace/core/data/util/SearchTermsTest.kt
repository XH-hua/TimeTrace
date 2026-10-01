package com.timetrace.core.data.util

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTermsTest {

    @Test
    fun splitsOnAnyRunOfWhitespace() {
        assertEquals(listOf("会议", "记录"), SearchTerms.words("  会议   记录 "))
        assertEquals(listOf("a", "b"), SearchTerms.words("a\tb"))
    }

    @Test
    fun dropsWordsPastTheSqlSlots() {
        assertEquals(listOf("a", "b", "c", "d"), SearchTerms.words("a b c d e f"))
        assertEquals(SearchTerms.MAX_TERMS, SearchTerms.slots("a b c d e f").size)
    }

    @Test
    fun padsUnusedSlotsWithEmptyStrings() {
        assertEquals(listOf("会议", "", "", ""), SearchTerms.slots("会议"))
        assertEquals(listOf("", "", "", ""), SearchTerms.slots("   "))
    }
}
