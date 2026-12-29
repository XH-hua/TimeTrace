package com.timetrace.core.data.backup

import com.timetrace.core.data.local.entity.toEntity
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.TodoReminderScheduler
import com.timetrace.core.data.security.VaultCrypto
import com.timetrace.core.data.security.VaultRepository
import java.util.Base64
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class BackupArchiveTest {
    private val legacy = """{"version":1,"format":"timetrace-backup","appVersion":"0.5","exportedAt":1,
        "counts":{"notes":0,"tags":0,"todos":0,"focusSessions":0},
        "notes":[],"tags":[],"todos":[],"focusSessions":[]}"""

    @Test fun emptyVaultStillRequiresPassphraseOrRecoveryCodeBeforeRestore() {
        val key = VaultCrypto.randomBytes(32)
        val password = "test passphrase"
        val recovery = VaultCrypto.generateRecoveryCode()
        fun wrapping(secret: String, aad: String): String {
            val salt = VaultCrypto.randomBytes(16)
            val kek = VaultCrypto.deriveKek(secret.toCharArray(), salt, 1000)
            val wrapped = VaultCrypto.seal(kek, key, aad.toByteArray())
            return """"kdf":{"algo":"PBKDF2-HMAC-SHA256","iterations":1000,
                "salt":"${Base64.getEncoder().encodeToString(salt)}"},"wrappedKey":"$wrapped""""
        }
        val primary = wrapping(password, VaultRepository.AAD_VAULT)
        val fallback = wrapping(VaultCrypto.normalizeRecoveryCode(recovery), VaultRepository.AAD_RECOVERY)
        val zip = BackupArchive.pack("""{"version":2,"format":"timetrace-backup","appVersion":"0.9.10","exportedAt":1,
            "vault":{"version":1,$primary,"recovery":{$fallback}},
            "counts":{"notes":0,"privateNotes":0,"folders":0,"tags":0,"todos":0,"focusSessions":0},
            "notes":[],"folders":[],"tags":[],"todos":[],"focusSessions":[]}""")
        val preview = parseBackup(BackupArchive.decode(zip)).summary
        assertTrue(preview.hasVault)
        assertEquals(0, preview.privateNotes)
        for (secret in listOf("", "wrong")) {
            assertThrows(IllegalStateException::class.java) { parseForRestore(zip, secret) }
        }
        assertEquals(preview, parseForRestore(zip, password).summary)
        assertEquals(preview, parseForRestore(zip, recovery).summary)
    }

    @Test fun reconciliationCancelsBeforeReschedulingAndContinuesAfterAlarmFailures() = runBlocking {
        val calls = mutableListOf<String>()
        val scheduler = object : TodoReminderScheduler {
            override fun cancel(todoId: String) {
                calls += "cancel $todoId"
                if (todoId == "bad") error("cancel failed")
            }
            override fun schedule(todo: Todo) {
                calls += "schedule ${todo.id} ${todo.reminderAt}"
                if (todo.id == "bad") error("schedule failed")
            }
        }
        val restored = Todo("same", date = 1, createdAt = 1, updatedAt = 1,
            reminderAt = 42, reminderEnabled = true).toEntity()
        assertFalse(reconcileReminders(scheduler, listOf("same")) { listOf(restored) })
        assertEquals(listOf("cancel same", "schedule same 42"), calls)
        calls.clear()
        assertTrue(reconcileReminders(scheduler, listOf("bad", "old")) {
            listOf(restored.copy(id = "bad"), restored)
        })
        assertEquals(listOf("cancel bad", "cancel old", "schedule bad 42", "schedule same 42"), calls)
        assertTrue(reconcileReminders(scheduler, emptyList()) { error("query failed") })
    }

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
        assertFalse(parseForRestore(BackupArchive.pack(v2), "").summary.hasVault)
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
