package com.timetrace.core.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The reader has to accept exactly what the writer produces, including the awkward
 * characters a memo body can contain. A backup nobody can restore is not a backup.
 */
class JsonReaderTest {

    @Test
    fun readsObjectsArraysAndScalars() {
        val value = JsonReader.parse("""{"a": 1, "b": "x", "c": true, "d": null, "e": [1, 2]}""")
        val obj = value.objOrNull()!!
        assertEquals(1L, obj.long("a"))
        assertEquals("x", obj.str("b"))
        assertEquals(true, obj.bool("c"))
        assertEquals(JsonValue.Null, obj.fields["d"])
        assertEquals(2, obj.arr("e").size)
    }

    @Test
    fun readsEscapesIncludingUnicode() {
        val obj = JsonReader.parse("""{"s": "a\"b\\c\nd\u0007\u4f1a"}""").objOrNull()!!
        assertEquals("a\"b\\c\nd\u0007会", obj.str("s"))
    }

    @Test
    fun roundTripsWhatTheExporterWrites() {
        val original = "会议记录 \"2026\"\n第二行\ttab\\slash"
        val encoded = "{\"s\": " + jsonString(original) + "}"
        assertEquals(original, JsonReader.parse(encoded).objOrNull()!!.str("s"))
    }

    @Test
    fun rejectsMalformedInput() {
        val bad = listOf("{", "{\"a\": }", "[1,]", "{\"a\" 1}", "\"unterminated", "tru")
        for (text in bad) {
            val failed = try {
                JsonReader.parse(text); false
            } catch (expected: JsonParseException) {
                true
            }
            assertTrue("应当拒绝：" + text, failed)
        }
    }
}
