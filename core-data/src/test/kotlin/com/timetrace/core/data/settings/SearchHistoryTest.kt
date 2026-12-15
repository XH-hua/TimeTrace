package com.timetrace.core.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchHistoryTest {

    @Test
    fun arbitraryUnicodeQueriesRoundTripWithoutSharingADelimiter() {
        val terms = listOf("会议.记录", "a/b?c=d", "第一行\n第二行")
        assertEquals(terms, decodeSearchHistory(encodeSearchHistory(terms)))
    }

    @Test
    fun mergeMovesARepeatToTheFrontAndKeepsTenUniqueTerms() {
        val existing = (1..10).map { "query-$it" }
        val merged = mergeSearchHistory(existing, "query-5")
        assertEquals("query-5", merged.first())
        assertEquals(10, merged.size)
        assertEquals(1, merged.count { it == "query-5" })
        assertEquals("query-1", merged[1])
        assertEquals("query-10", merged.last())
    }

    @Test
    fun corruptEncodingEntriesAreIgnoredInsteadOfBreakingTheScreen() {
        val decoded = decodeSearchHistory("not-valid-base64!.5Lya6K6u")
        assertTrue(decoded.contains("会议"))
    }
}
