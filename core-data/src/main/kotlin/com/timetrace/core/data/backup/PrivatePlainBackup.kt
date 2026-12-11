package com.timetrace.core.data.backup

import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteColor

/**
 * Marker for the plaintext private-note copy. Distinct from [BACKUP_FORMAT] on purpose:
 * a full backup *replaces* every table, while this file only carries 隐私备忘录 and is
 * merged in, so the importer must never route one through the other's path.
 */
const val PRIVATE_PLAIN_FORMAT = "timetrace-private-plain"

/** Bumped if the plaintext copy's shape changes. */
const val PRIVATE_PLAIN_VERSION = 1

/**
 * One private memo as it appears in the plaintext copy.
 *
 * Folder metadata is written by *both* id and name: the id makes a restore on the same
 * device keep its folder, and the name lets a restore elsewhere still land somewhere
 * sensible when the folder ids differ.
 */
data class PlainPrivateNote(
    val id: String,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val color: Int,
    val folderId: String?,
    val folderName: String?
)

/**
 * Reads and writes the **plaintext** copy of 隐私备忘录.
 *
 * This is the one file the app produces that contains private memo text in the clear. It
 * exists because a user may want their private notes readable outside the app (or moved to
 * another vault), and the whole-database backup cannot serve that — its private rows are
 * ciphertext for the exporting vault's key.
 *
 * The file deliberately carries **no** vault block, no passphrase material and no tags:
 * importing it has to re-encrypt the text under the *receiving* device's vault key, so it
 * can never smuggle the exporter's key material across. The caller is responsible for
 * authenticating the user before writing it; see PrivacyScreen.
 */
object PrivatePlainBackup {

    fun encode(
        notes: List<Note>,
        folderNames: Map<String, String>,
        appVersion: String,
        now: Long = System.currentTimeMillis()
    ): String {
        val out = StringBuilder(2048)
        out.append("{\n")
        out.append("  \"format\": ").append(jsonString(PRIVATE_PLAIN_FORMAT)).append(",\n")
        out.append("  \"version\": ").append(PRIVATE_PLAIN_VERSION).append(",\n")
        out.append("  \"appVersion\": ").append(jsonString(appVersion)).append(",\n")
        out.append("  \"exportedAt\": ").append(now).append(",\n")
        out.append("  \"counts\": {\"notes\": ").append(notes.size).append("},\n")
        out.append("  \"notes\": [")
        if (notes.isEmpty()) {
            out.append("]\n")
        } else {
            out.append("\n")
            notes.forEachIndexed { index, note ->
                out.append("    {\n")
                out.append("      \"id\": ").append(jsonString(note.id)).append(",\n")
                out.append("      \"title\": ").append(jsonString(note.title)).append(",\n")
                out.append("      \"content\": ").append(jsonString(note.content)).append(",\n")
                out.append("      \"createdAt\": ").append(note.createdAt).append(",\n")
                out.append("      \"updatedAt\": ").append(note.updatedAt).append(",\n")
                out.append("      \"isPinned\": ").append(note.isPinned).append(",\n")
                out.append("      \"isArchived\": ").append(note.isArchived).append(",\n")
                out.append("      \"color\": ").append(note.color.ordinal).append(",\n")
                out.append("      \"folderId\": ")
                    .append(note.folderId?.let(::jsonString) ?: "null").append(",\n")
                out.append("      \"folderName\": ")
                    .append(folderNames[note.folderId]?.let(::jsonString) ?: "null").append("\n")
                out.append("    }")
                if (index < notes.lastIndex) out.append(",")
                out.append("\n")
            }
            out.append("  ]\n")
        }
        out.append("}\n")
        return out.toString()
    }

    /** Parses a plaintext copy; throws [JsonParseException] for anything else. */
    fun decode(json: String): List<PlainPrivateNote> {
        val root = JsonReader.parse(json).objOrNull()
            ?: throw JsonParseException("私密备份不是一个 JSON 对象")
        return decode(root)
    }

    fun decode(root: JsonValue.Obj): List<PlainPrivateNote> {
        val format = root.str("format")
            ?: throw JsonParseException("私密备份缺少 format 字段")
        if (format != PRIVATE_PLAIN_FORMAT) {
            throw JsonParseException("这不是时迹的私密备忘明文副本（format=" + format + "）")
        }
        val version = root.int("version") ?: 0
        if (version > PRIVATE_PLAIN_VERSION) {
            throw JsonParseException("私密备份来自更新的版本（" + version + "），请先升级应用")
        }
        return root.arr("notes").map { element ->
            val obj = element.objOrNull()
                ?: throw JsonParseException("私密备份的 notes 里有非对象元素")
            PlainPrivateNote(
                id = obj.str("id") ?: throw JsonParseException("私密备忘缺少 id"),
                title = obj.str("title").orEmpty(),
                content = obj.str("content").orEmpty(),
                createdAt = obj.long("createdAt") ?: 0L,
                updatedAt = obj.long("updatedAt") ?: 0L,
                isPinned = obj.bool("isPinned") ?: false,
                isArchived = obj.bool("isArchived") ?: false,
                color = (obj.int("color") ?: 0)
                    .coerceIn(0, NoteColor.entries.lastIndex),
                folderId = obj.str("folderId"),
                folderName = obj.str("folderName")
            )
        }
    }
}
