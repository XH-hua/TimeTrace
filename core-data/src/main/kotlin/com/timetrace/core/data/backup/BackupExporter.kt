package com.timetrace.core.data.backup

import com.timetrace.core.data.local.dao.FolderDao
import com.timetrace.core.data.local.dao.FocusSessionDao
import com.timetrace.core.data.local.dao.NoteDao
import com.timetrace.core.data.local.dao.TagDao
import com.timetrace.core.data.local.dao.TodoDao

/** Marker written into every document so an importer can recognise its own files. */
const val BACKUP_FORMAT = "timetrace-backup"

/** Bumped whenever the document shape changes, so an importer can branch on it. */
const val BACKUP_VERSION = 1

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
 */
class BackupExporter(
    private val noteDao: NoteDao,
    private val todoDao: TodoDao,
    private val focusDao: FocusSessionDao,
    private val tagDao: TagDao,
    private val folderDao: FolderDao
) {

    suspend fun exportJson(
        appVersion: String,
        now: Long = System.currentTimeMillis()
    ): String {
        val tags = tagDao.allIncludingDeleted()
        val notes = noteDao.allWithTags()
        val todos = todoDao.allWithTags()
        val sessions = focusDao.all()
        val folders = folderDao.allIncludingDeleted()

        val out = StringBuilder(4096)
        out.append("{\n")
        out.append("  \"format\": ").append(jsonString(BACKUP_FORMAT)).append(",\n")
        out.append("  \"version\": ").append(BACKUP_VERSION).append(",\n")
        out.append("  \"appVersion\": ").append(jsonString(appVersion)).append(",\n")
        out.append("  \"exportedAt\": ").append(now).append(",\n")
        out.append("  \"counts\": {")
        out.append("\"tags\": ").append(tags.size)
        out.append(", \"notes\": ").append(notes.size)
        out.append(", \"todos\": ").append(todos.size)
        out.append(", \"focusSessions\": ").append(sessions.size)
        out.append(", ").append("\"folders\": ").append(folders.size)
        out.append("},\n")

        appendArray(out, "tags", tags.map { EntityJson.tagToJson(it) })
        appendArray(out, "notes", notes.map { EntityJson.noteToJson(it.note, it.tags.map { tag -> tag.id }) })
        appendArray(out, "todos", todos.map { EntityJson.todoToJson(it.todo, it.tags.map { tag -> tag.id }) })
        appendArray(out, "folders", folders.map { EntityJson.folderToJson(it) })
        appendArray(out, "focusSessions", sessions.map { EntityJson.focusToJson(it) }, last = true)
        out.append("}\n")
        return out.toString()
    }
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
