package com.timetrace.core.data.backup

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The exporter is only as good as its escaping: a memo body containing a quote or a
 * newline must not be able to produce a file that will not parse.
 */
class BackupExporterTest {

    @Test
    fun escapesQuotesAndBackslashes() {
        assertEquals("\"a\\\"b\"", jsonString("a\"b"))
        assertEquals("\"a\\\\b\"", jsonString("a\\b"))
    }

    @Test
    fun escapesControlCharacters() {
        assertEquals("\"line1\\nline2\"", jsonString("line1\nline2"))
        assertEquals("\"tab\\there\"", jsonString("tab\there"))
        assertEquals("\"bell\\u0007\"", jsonString("bell\u0007"))
    }

    @Test
    fun leavesOrdinaryTextAlone() {
        assertEquals("\"会议记录 2026\"", jsonString("会议记录 2026"))
        assertEquals("\"\"", jsonString(""))
    }
}
