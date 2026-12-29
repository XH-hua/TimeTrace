package com.timetrace.core.data.backup

import androidx.room.withTransaction
import com.timetrace.core.data.local.TimeTraceDatabase
import com.timetrace.core.data.security.VaultMeta
import com.timetrace.core.data.security.BackupVault

/** Marker written into every document so an importer can recognise its own files. */
const val BACKUP_FORMAT = "timetrace-backup"

/**
 * Bumped whenever the document shape changes, so an importer can branch on it.
 *
 * 2 (隐私备忘录): the document gained an optional `vault` block and every memo an
 * `isPrivate` flag. A version-2 file without private memos is otherwise identical to a
 * version-1 one, which is why the importer treats `vault` as optional.
 */
const val BACKUP_VERSION = 2

/**
 * Serialises the whole database into one JSON document.
 *
 * Hand-rolled rather than taken from kotlinx.serialization: the shape is fixed and
 * small, the app ships without a serialisation dependency, and the output is meant to
 * be readable by a person or a script as well as importable later.
 *
 * Per-row bodies come from [EntityJson] so the backup and the 坚果云 sync files cannot
 * drift apart. Trash rows are included on purpose: a backup that quietly dropped the
 * recycle bin would not be a backup.
 *
 * Private memos are written as their ciphertext plus the vault's wrapped key material
 * ([VaultMeta]). The file therefore carries no usable secret on its own — the passphrase
 * that wrapped the vault key is still required — but a fresh install can unlock the
 * restored rows with the same passphrase the exporting device used.
 */
class BackupExporter(
    private val database: TimeTraceDatabase,
    private val vault: BackupVault? = null
) {
    private val noteDao get() = database.noteDao()
    private val todoDao get() = database.todoDao()
    private val focusDao get() = database.focusDao()
    private val tagDao get() = database.tagDao()
    private val folderDao get() = database.folderDao()

    class Archive internal constructor(val bytes: ByteArray, val summary: ImportSummary, internal val meta: VaultMeta?)

    suspend fun exportZip(appVersion: String): ByteArray = archive(appVersion).bytes

    suspend fun archive(appVersion: String): Archive {
        val json = exportJson(appVersion)
        val parsed = parseBackup(json)
        return Archive(BackupArchive.pack(json), parsed.summary, parsed.meta)
    }

    suspend fun exportJson(
        appVersion: String,
        now: Long = System.currentTimeMillis()
    ): String = database.withTransaction { document(appVersion, now) }

    private suspend fun document(appVersion: String, now: Long): String {
        val tags = tagDao.allIncludingDeleted()
        val notes = noteDao.allWithTags()
        val todos = todoDao.allWithTags()
        val sessions = focusDao.all()
        val folders = folderDao.allIncludingDeleted()
        val vaultMeta = vault?.exportMeta()
        val privateNotes = notes.count { it.note.isPrivate }
        require(privateNotes == 0 || vaultMeta != null) { "私密备忘缺少 vault，已中止备份" }
        vaultMeta?.validate()
        notes.filter { it.note.isPrivate }.forEach {
            validateCiphertext(it.note.title, it.note.content)
        }

        val out = StringBuilder(4096)
        out.append("{\n")
        out.append("  \"format\": ").append(jsonString(BACKUP_FORMAT)).append(",\n")
        out.append("  \"version\": ").append(BACKUP_VERSION).append(",\n")
        out.append("  \"appVersion\": ").append(jsonString(appVersion)).append(",\n")
        out.append("  \"exportedAt\": ").append(now).append(",\n")
        out.append("  \"counts\": {")
        out.append("\"tags\": ").append(tags.size)
        out.append(", \"notes\": ").append(notes.size)
        out.append(", \"privateNotes\": ").append(privateNotes)
        out.append(", \"todos\": ").append(todos.size)
        out.append(", \"focusSessions\": ").append(sessions.size)
        out.append(", ").append("\"folders\": ").append(folders.size)
        out.append("},\n")

        if (vaultMeta != null) {
            out.append("  \"vault\": ")
            appendVault(out, vaultMeta)
            out.append(",\n")
        }

        appendArray(out, "tags", tags.map { EntityJson.tagToJson(it) })
        appendArray(out, "notes", notes.map { EntityJson.noteToJson(it.note, it.tags.map { tag -> tag.id }) })
        appendArray(out, "todos", todos.map { EntityJson.todoToJson(it.todo, it.tags.map { tag -> tag.id }) })
        appendArray(out, "folders", folders.map { EntityJson.folderToJson(it) })
        appendArray(out, "focusSessions", sessions.map { EntityJson.focusToJson(it) }, last = true)
        out.append("}\n")
        return out.toString()
    }
}

/**
 * The vault block: everything needed to unwrap the vault key with the passphrase the
 * exporting device used. No plaintext key, no passphrase, no recovery code.
 */
private fun appendVault(out: StringBuilder, meta: VaultMeta) {
    out.append("{\n")
    out.append("    \"version\": 1,\n")
    out.append("    \"kdf\": {")
    out.append("\"algo\": ").append(jsonString("PBKDF2-HMAC-SHA256"))
    out.append(", \"iterations\": ").append(meta.iterations)
    out.append(", \"salt\": ").append(jsonString(meta.saltB64))
    out.append("},\n")
    out.append("    \"wrappedKey\": ").append(jsonString(meta.wrappedKey)).append(",\n")
    out.append("    \"recovery\": {")
    out.append("\"kdf\": {")
    out.append("\"iterations\": ").append(meta.recoveryIterations)
    out.append(", \"salt\": ").append(jsonString(meta.recoverySaltB64))
    out.append("}, ")
    out.append("\"wrappedKey\": ").append(jsonString(meta.wrappedKeyRecovery))
    out.append("}\n")
    out.append("  }")
}

private fun appendArray(
    out: StringBuilder,
    name: String,
    items: List<String>,
    last: Boolean = false
) {
    out.append("  \"").append(name).append("\": [")
    if (items.isEmpty()) {
        out.append("]")
    } else {
        out.append("\n")
        items.forEachIndexed { index, item ->
            out.append("    ").append(item)
            if (index < items.size - 1) out.append(",")
            out.append("\n")
        }
        out.append("  ]")
    }
    out.append(if (last) "\n" else ",\n")
}

/**
 * Quotes and escapes one string for JSON. Control characters are emitted as \uXXXX
 * because a memo body really can contain them and a raw newline would break the file.
 */
internal fun jsonString(value: String): String {
    val out = StringBuilder(value.length + 2)
    out.append('"')
    for (ch in value) {
        when (ch) {
            '"' -> out.append("\\\"")
            '\\' -> out.append("\\\\")
            '\n' -> out.append("\\n")
            '\r' -> out.append("\\r")
            '\t' -> out.append("\\t")
            '\b' -> out.append("\\b")
            '\u000C' -> out.append("\\f")
            else -> if (ch < ' ') {
                out.append("\\u").append(String.format("%04x", ch.code))
            } else {
                out.append(ch)
            }
        }
    }
    out.append('"')
    return out.toString()
}
