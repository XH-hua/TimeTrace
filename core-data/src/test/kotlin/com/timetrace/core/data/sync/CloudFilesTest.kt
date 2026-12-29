package com.timetrace.core.data.sync

import com.timetrace.core.data.backup.JsonParseException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CloudFilesTest {
    @Test
    fun distinguishesEmptyRowsFromDamagedFiles() {
        val empty = CloudFiles.encode("notes", emptyList(), 0)
        assertEquals(emptyList<Any>(), CloudFiles.decode(empty, "notes"))
        val row = """{"id":"note-1"}"""
        val duplicate = CloudFiles.encode("notes", listOf(row, row), 0)
        val missing = """{"format":"timetrace-sync","version":1,"kind":"notes"}"""
        val wrongType = empty.replace("[]", "{}")
        val wrongVersion = empty.replace("version\": 1", "version\": 2")
        val badFlag = CloudFiles.encode("notes", listOf("""{"id":"x","isPrivate":"true"}"""), 0)
        assertEquals(1, CloudFiles.decode(CloudFiles.encode("notes", listOf(row), 0), "notes").size)
        for (file in listOf(duplicate, missing, wrongType, wrongVersion, badFlag)) {
            assertThrows(JsonParseException::class.java) { CloudFiles.decode(file, "notes") }
        }
        assertThrows(JsonParseException::class.java) { CloudFiles.decode(empty, "todos") }
    }
}
