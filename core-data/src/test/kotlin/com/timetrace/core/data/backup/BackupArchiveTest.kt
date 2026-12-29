package com.timetrace.core.data.backup

import com.timetrace.core.data.model.NoteColor
import org.junit.Assert.*
import org.junit.Test

class BackupArchiveTest {
    private val legacy = """{"version":1,"format":"timetrace-backup","appVersion":"0.5","exportedAt":1,
        "counts":{"notes":0,"tags":0,"todos":0,"focusSessions":0},
        "notes":[],"tags":[],"todos":[],"focusSessions":[]}"""

    @Test fun noteColorsAcceptPresetsAndOpaqueArgbOnly() {
        fun backup(color: Number) = """{"version":2,"format":"timetrace-backup","appVersion":"0.9.10","exportedAt":1,
            "counts":{"notes":1,"privateNotes":0,"folders":0,"tags":0,"todos":0,"focusSessions":0},
            "notes":[{"id":"n","title":"","content":"","createdAt":1,"updatedAt":1,"isDeleted":false,
            "deletedAt":null,"isPinned":false,"isArchived":false,"reminderAt":null,"color":$color,
            "folderId":null,"isPrivate":false,"tagIds":[]}],"folders":[],"tags":[],"todos":[],"focusSessions":[]}"""
        for (color in listOf(0, 6, NoteColor.custom(0x7A8B9C).raw, -1)) {
            val zip = BackupArchive.pack(backup(color))
            assertEquals(1, parseBackup(BackupArchive.decode(zip)).summary.notes)
        }
        for (color in listOf<Number>(7, 999, -0x02000000, -1.5, 2147483648L, -2147483649L)) {
            assertThrows(IllegalArgumentException::class.java) { parseBackup(backup(color)) }
        }
    }

    @Test fun roundTripAndTruncation() {
        val zip = BackupArchive.pack(legacy)
        assertEquals(legacy, BackupArchive.decode(zip))
        assertEquals(0, parseBackup(BackupArchive.decode(legacy.toByteArray())).summary.notes)
        val v2 = legacy.replace("\"version\":1", "\"version\":2")
            .replace("\"counts\":{", "\"folders\":[],\"counts\":{\"folders\":0,\"privateNotes\":0,")
        assertEquals(0, parseBackup(v2).summary.total)
        assertEquals(0, parseBackup(BackupArchive.decode(BackupArchive.pack(v2))).summary.total)
        val broken = zip.copyOf().apply { this[size - 6] = 0 }
        val damaged = zip.copyOf().apply { this[44] = (this[44].toInt() xor 1).toByte() }
        for (file in listOf(zip.copyOf(zip.size - 1), broken, damaged, byteArrayOf(80))) {
            assertTrue(runCatching { BackupArchive.decode(file) }.isFailure)
        }
    }

    @Test fun missingAndDuplicateFieldsFail() {
        val tag = """{"id":"a","color":0,"name":"t","createdAt":1,"updatedAt":1,"isDeleted":false,"deletedAt":null}"""
        val two = legacy.replace("\"tags\":0", "\"tags\":2").replace("\"tags\":[]", "\"tags\":[$tag,$tag]")
        val differentId = two.replaceFirst("\"id\":\"a\"", "\"id\":\"b\"")
        assertEquals(2, parseBackup(differentId.replaceFirst("\"t\"", "\"x\"")).summary.tags)
        for (bad in listOf(
            legacy.replace("notes", "invalid"), legacy.replace("[]", "null"),
            legacy.replace("appVersion", "app"), legacy.replace("counts", "missing"),
            legacy.replace("exportedAt\":1", "exportedAt\":1.5"),
            legacy.replace("\"notes\":0", "\"notes\":1"),
            two, differentId, legacy.replaceFirst("1,", "1,\"version\":1,")
        )) assertTrue(runCatching { parseBackup(bad) }.isFailure)
    }

    @Test fun invalidJsonNeverEntersReplacement() {
        for (bad in listOf("01", "-.2", "1e", "1.", "2e999", "\"a\nb\"", "[".repeat(1000))) {
            assertThrows(JsonParseException::class.java) { JsonReader.parse(bad) }
        }
    }
}
