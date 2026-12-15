package com.timetrace.core.data.backup

import androidx.room.withTransaction
import com.timetrace.core.data.local.TimeTraceDatabase
import com.timetrace.core.data.local.entity.NoteTagCrossRef
import com.timetrace.core.data.local.entity.TodoTagCrossRef
import com.timetrace.core.data.local.entity.toDomain
import com.timetrace.core.data.repository.TodoReminderScheduler
import com.timetrace.core.data.security.VaultMeta
import com.timetrace.core.data.security.VaultRepository

/** What a restore actually put back, for the confirmation message. */
data class ImportSummary(
    val notes: Int,
    val todos: Int,
    val focusSessions: Int,
    val tags: Int,
    val folders: Int,
    /** Subset of [notes] that came back as 隐私备忘录 (ciphertext, needs the same passphrase). */
    val privateNotes: Int = 0
)

/**
 * Restores a document written by [BackupExporter].
 *
 * This is a **replace**, not a merge: every table is cleared and the file's rows are
 * inserted. A merge would need per-row conflict rules, and a restore that silently kept
 * a stale local row would be worse than no restore at all. The caller warns first.
 *
 * The whole swap happens inside one transaction, so a malformed file throws before
 * anything is deleted instead of leaving the database half-wiped. Private memos are
 * written back exactly as they were stored — ciphertext — and the vault block replaces
 * the local vault **after** the database swap succeeded, so a failed import cannot leave
 * a vault that does not match the rows.
 *
 * Row bodies are parsed by [EntityJson] — the same code the 坚果云 sync uses — so a
 * restored row and a synced row can never diverge. Restored rows come back marked dirty
 * with no remote etag: whatever returns is local-only state the next sync must upload.
 */
class BackupImporter(
    private val database: TimeTraceDatabase,
    private val vault: VaultRepository? = null,
    private val todoReminders: TodoReminderScheduler? = null
) {

    suspend fun import(json: String): ImportSummary {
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

        // Absent in version-1 files and in version-2 files written without 隐私备忘录.
        val vaultMeta = (root.fields["vault"] as? JsonValue.Obj)?.let { parseVaultMeta(it) }

        // Alarms live outside Room, so replacing the table does not remove them. Keep the
        // ids that existed before the swap, then reconcile them only after the database
        // transaction succeeded. A failed import therefore leaves the live alarms intact.
        val oldReminderIds = database.todoDao().pendingReminders().map { it.id }
        val summary = database.withTransaction { replaceEverything(root) }

        // Only once the rows are in place: the vault that wraps them has to describe the
        // same key material, otherwise every private memo in the restore is unreadable.
        if (vaultMeta != null) vault?.adoptFromBackup(vaultMeta)
        todoReminders?.let { scheduler ->
            oldReminderIds.forEach(scheduler::cancel)
            database.todoDao().pendingReminders()
                .map { it.toDomain() }
                .forEach(scheduler::schedule)
        }
        return summary
    }

    private suspend fun replaceEverything(root: JsonValue.Obj): ImportSummary {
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

        return ImportSummary(
            notes = notes.size,
            todos = todos.size,
            focusSessions = sessions.size,
            tags = tags.size,
            folders = folders.size,
            privateNotes = notes.count { it.isPrivate }
        )
    }
}

private fun JsonValue.requireObject(where: String): JsonValue.Obj =
    objOrNull() ?: throw JsonParseException(where + " 里有非对象元素")

/**
 * Reads the `vault` block. Missing recovery material is tolerated (a hand-trimmed file),
 * in which case the restore still unlocks with the passphrase but offers no recovery code.
 */
private fun parseVaultMeta(o: JsonValue.Obj): VaultMeta {
    val kdf = (o.fields["kdf"] as? JsonValue.Obj)
        ?: throw JsonParseException("备份里的 vault 缺少 kdf")
    val recovery = o.fields["recovery"] as? JsonValue.Obj
    val recoveryKdf = recovery?.fields?.get("kdf") as? JsonValue.Obj
    val iterations = kdf.int("iterations") ?: throw JsonParseException("vault.kdf 缺少 iterations")
    val salt = kdf.str("salt") ?: throw JsonParseException("vault.kdf 缺少 salt")
    return VaultMeta(
        iterations = iterations,
        saltB64 = salt,
        wrappedKey = o.str("wrappedKey") ?: throw JsonParseException("vault 缺少 wrappedKey"),
        recoveryIterations = recoveryKdf?.int("iterations") ?: iterations,
        recoverySaltB64 = recoveryKdf?.str("salt") ?: salt,
        wrappedKeyRecovery = recovery?.str("wrappedKey").orEmpty()
    )
}
