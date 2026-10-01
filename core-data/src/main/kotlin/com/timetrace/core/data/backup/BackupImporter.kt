package com.timetrace.core.data.backup

import androidx.room.withTransaction
import com.timetrace.core.data.local.TimeTraceDatabase
import com.timetrace.core.data.local.entity.NoteTagCrossRef
import com.timetrace.core.data.local.entity.TodoTagCrossRef

/** What a restore actually put back, for the confirmation message. */
data class ImportSummary(
    val notes: Int,
    val todos: Int,
    val focusSessions: Int,
    val tags: Int,
    val folders: Int
)

/**
 * Restores a document written by [BackupExporter].
 *
 * This is a **replace**, not a merge: every table is cleared and the file's rows are
 * inserted. A merge would need per-row conflict rules, and a restore that silently kept
 * a stale local row would be worse than no restore at all. The caller warns first.
 *
 * The whole swap happens inside one transaction, so a malformed file throws before
 * anything is deleted instead of leaving the database half-wiped.
 *
 * Row bodies are parsed by [EntityJson] — the same code the 坚果云 sync uses — so a
 * restored row and a synced row can never diverge. Restored rows come back marked dirty
 * with no remote etag: whatever returns is local-only state the next sync must upload.
 */
class BackupImporter(private val database: TimeTraceDatabase) {

    suspend fun import(json: String): ImportSummary = database.withTransaction {
        val root = JsonReader.parse(json).objOrNull()
            ?: throw JsonParseException("备份文件不是一个 JSON 对象")

        val format = root.str("format")
            ?: throw JsonParseException("备份文件缺少 format 字段")
        if (format != BACKUP_FORMAT) {
            throw JsonParseException("这不是时迹的备份文件（format=" + format + "）")
        }
        val version = root.int("version") ?: 0
        if (version > BACKUP_VERSION) {
            throw JsonParseException("备份来自更新的版本（" + version + "），请先升级应用")
        }

        val tags = root.arr("tags").map { element ->
            EntityJson.tagFromObj(element.requireObject("tags"))
        }

        val noteLinks = ArrayList<NoteTagCrossRef>()
        val notes = root.arr("notes").map { element ->
            val (entity, tagIds) = EntityJson.noteFromObj(element.requireObject("notes"))
            tagIds.forEach { tagId -> noteLinks.add(NoteTagCrossRef(noteId = entity.id, tagId = tagId)) }
            entity
        }

        val todoLinks = ArrayList<TodoTagCrossRef>()
        val todos = root.arr("todos").map { element ->
            val (entity, tagIds) = EntityJson.todoFromObj(element.requireObject("todos"))
            tagIds.forEach { tagId -> todoLinks.add(TodoTagCrossRef(todoId = entity.id, tagId = tagId)) }
            entity
        }

        val sessions = root.arr("focusSessions").map { element ->
            EntityJson.focusFromObj(element.requireObject("focusSessions"))
        }

        // Absent in backups written before 文件夹 existed; an empty list is the right answer.
        val folders = root.arr("folders").map { element ->
            EntityJson.folderFromObj(element.requireObject("folders"))
        }

        val noteDao = database.noteDao()
        val todoDao = database.todoDao()
        val focusDao = database.focusDao()
        val tagDao = database.tagDao()

        // Order matters: join tables first, then the rows they point at.
        tagDao.deleteAllNoteTags()
        tagDao.deleteAllTodoTags()
        noteDao.deleteAll()
        todoDao.deleteAll()
        focusDao.deleteAll()
        tagDao.deleteAll()
        database.folderDao().deleteAll()

        if (tags.isNotEmpty()) tagDao.insertAll(tags)
        if (notes.isNotEmpty()) noteDao.insertAll(notes)
        if (todos.isNotEmpty()) todoDao.insertAll(todos)
        if (sessions.isNotEmpty()) focusDao.insertAll(sessions)
        if (noteLinks.isNotEmpty()) tagDao.insertNoteTags(noteLinks)
        if (todoLinks.isNotEmpty()) tagDao.insertTodoTags(todoLinks)
        if (folders.isNotEmpty()) database.folderDao().insertAll(folders)

        ImportSummary(
            notes = notes.size,
            todos = todos.size,
            focusSessions = sessions.size,
            tags = tags.size,
            folders = folders.size
        )
    }
}

private fun JsonValue.requireObject(where: String): JsonValue.Obj =
    objOrNull() ?: throw JsonParseException(where + " 里有非对象元素")
