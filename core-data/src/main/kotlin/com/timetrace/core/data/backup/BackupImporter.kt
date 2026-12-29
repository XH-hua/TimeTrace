package com.timetrace.core.data.backup

import androidx.room.withTransaction
import com.timetrace.core.data.local.TimeTraceDatabase
import com.timetrace.core.data.local.entity.NoteTagCrossRef
import com.timetrace.core.data.local.entity.TodoEntity
import com.timetrace.core.data.local.entity.TodoTagCrossRef
import com.timetrace.core.data.local.entity.toDomain
import com.timetrace.core.data.repository.TodoReminderScheduler
import com.timetrace.core.data.security.VaultMeta
import com.timetrace.core.data.security.BackupVault
import com.timetrace.core.data.settings.SettingsRepository
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Serialize library replacement with sync, conversion and connection changes. */
val dataOperations = Mutex()

internal data class ParsedBackup(val root: JsonValue.Obj, val meta: VaultMeta?, val summary: ImportSummary)

internal fun parseBackup(json: String): ParsedBackup {
    val root = JsonReader.parse(json).objOrNull() ?: error("备份格式错误")
    require(root.str("format") == BACKUP_FORMAT && root.num("version") in listOf(1.0, 2.0)) { "备份格式或版本不受支持" }
    val version = root.int("version")!!
    val meta = root.fields["vault"]?.let {
        require(version == 2)
        parseVaultMeta(it.requireObject("vault")).also { m -> m.validate() }
    }
    return ParsedBackup(root, meta, validateRows(root, version, meta))
}

internal fun parseForRestore(bytes: ByteArray, secret: String): ParsedBackup {
    val target = parseBackup(BackupArchive.decode(bytes))
    if (target.meta != null) verifyPrivate(target.root, target.meta, secret)
    return target
}

/** The stores are committed. Report alarm failures without aborting the remaining work. */
internal suspend fun reconcileReminders(
    scheduler: TodoReminderScheduler?,
    oldIds: List<String>,
    pendingReminders: suspend () -> List<TodoEntity>
): Boolean {
    if (scheduler == null) return false
    var warning = false
    oldIds.forEach { id ->
        runCatching { scheduler.cancel(id) }.onFailure { warning = true }
    }
    val restored = runCatching { pendingReminders() }.getOrElse { return true }
    restored.forEach { todo ->
        runCatching { scheduler.schedule(todo.toDomain()) }.onFailure { warning = true }
    }
    return warning
}

/** What a restore actually put back, for the confirmation message. */
data class ImportSummary(
    val notes: Int,
    val todos: Int,
    val focusSessions: Int,
    val tags: Int,
    val folders: Int,
    /** Subset of [notes] that came back as 隐私备忘录 (ciphertext, needs the same passphrase). */
    val privateNotes: Int = 0,
    val exportedAt: Long = 0,
    val reminderWarning: Boolean = false,
    val hasVault: Boolean = false
) {
    val total: Int get() = notes + todos + focusSessions + tags + folders
}

/** A durable marker keeps the old archive authoritative until both stores commit. */
class BackupImporter(
    private val database: TimeTraceDatabase,
    directory: File,
    private val vault: BackupVault? = null,
    private val todoReminders: TodoReminderScheduler? = null,
    private val settings: SettingsRepository? = null
) {
    private val exporter = BackupExporter(database, vault)
    private val snapshot = File(directory, "before-restore.zip")
    private val staging = File(directory, "before-restore.tmp")
    private val pending = File(directory, "restore.pending")
    val snapshotSize get() = snapshot.length()
    val interrupted get() = pending.exists()
    val needsRecovery get() = interrupted || staging.exists()

    suspend fun clearSnapshot() = dataOperations.withLock {
        check(!interrupted && snapshot.delete()) { "无法清理快照" }
    }

    fun preview(bytes: ByteArray) = parseBackup(BackupArchive.decode(bytes)).summary

    suspend fun import(json: String) = restore(json.toByteArray())

    suspend fun restore(bytes: ByteArray, secret: String = "") = dataOperations.withLock {
        applyRestore(parseForRestore(bytes, secret))
    }

    /** Only the app-owned, pre-restore snapshot is eligible for one-tap rollback. */
    suspend fun rollback() = dataOperations.withLock { applyRestore(previous()) }

    private fun previous(): ParsedBackup {
        val bytes = snapshot.inputStream().use(BackupArchive::read)
        return parseBackup(BackupArchive.decode(bytes))
    }

    private fun stage(bytes: ByteArray) {
        try {
            staging.outputStream().use {
                it.write(bytes)
                it.fd.sync()
            }
            check(staging.inputStream().use(BackupArchive::read).contentEquals(bytes)) { "留底快照校验失败" }
            Files.move(staging.toPath(), snapshot.toPath(),
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            pending.outputStream().use { it.write(1); it.fd.sync() }
        } finally {
            staging.delete()
        }
    }

    private suspend fun install(meta: VaultMeta?) {
        check(meta == null || vault != null) { "设备未提供隐私密钥存储" }
        vault?.replaceFromBackup(meta)
    }

    /** Run before exposing repositories to the UI or background workers. Idempotent across restarts. */
    suspend fun recoverInterrupted() = dataOperations.withLock {
        staging.delete()
        if (interrupted) recoverPrevious()
    }

    private suspend fun recoverPrevious() {
        val old = previous()
        val oldReminderIds = database.withTransaction {
            val ids = database.todoDao().pendingReminders().map { it.id }
            replaceEverything(old.root)
            if (vault?.exportMeta() != old.meta) install(old.meta)
            ids
        }
        settings?.resetSyncState()
        check(pending.delete()) { "无法完成恢复前回滚" }
        reconcileReminders(todoReminders, oldReminderIds) { database.todoDao().pendingReminders() }
    }

    private suspend fun applyRestore(target: ParsedBackup): ImportSummary {
        check(!interrupted) { "请重启以恢复上次操作" }
        check(vault != null || target.meta == null) { "设备未提供隐私密钥存储" }
        val caller = currentCoroutineContext()
        caller.ensureActive()
        var reminderWarning = false
        withContext(NonCancellable) {
            var committed = false
            var before: VaultMeta? = null
            val oldReminderIds = try {
                val ids = database.withTransaction {
                    // All reads and replacements see one database revision, including trash and reminders.
                    val old = exporter.archive("snapshot")
                    before = old.meta
                    caller.ensureActive()
                    stage(old.bytes)
                    val alarms = database.todoDao().pendingReminders().map { it.id }
                    replaceEverything(target.root)
                    caller.ensureActive()
                    install(target.meta)
                    caller.ensureActive()
                    settings?.resetSyncState()
                    caller.ensureActive()
                    alarms
                }
                committed = true
                caller.ensureActive()
                check(pending.delete()) { "无法提交恢复" }
                ids
            } catch (failure: Throwable) {
                // Room rolled itself back unless its transaction already returned. Do not
                // reinsert old rows in that case: local sync stamps must survive a failed attempt.
                if (interrupted) {
                    if (committed) recoverPrevious()
                    else {
                        if (vault?.exportMeta() != before) install(before)
                        check(pending.delete()) { "请重启以完成回滚" }
                    }
                }
                throw failure
            }
            reminderWarning = reconcileReminders(todoReminders, oldReminderIds) {
                database.todoDao().pendingReminders()
            }
        }
        caller.ensureActive()
        return target.summary.copy(reminderWarning = reminderWarning)
    }

    private suspend fun replaceEverything(root: JsonValue.Obj) {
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
    }
}

private fun JsonValue.requireObject(where: String): JsonValue.Obj =
    objOrNull() ?: throw JsonParseException(where + " 里有非对象元素")

/** Both password and recovery wrappings must be intact in a v2 vault. */
private fun parseVaultMeta(o: JsonValue.Obj): VaultMeta {
    val kdf = (o.fields["kdf"] as? JsonValue.Obj)
        ?: throw JsonParseException("备份里的 vault 缺少 kdf")
    require(o.num("version") == 1.0 && kdf.str("algo") == "PBKDF2-HMAC-SHA256")
    val recovery = o.fields["recovery"] as? JsonValue.Obj ?: error("缺少恢复码信息")
    val recoveryKdf = recovery.fields["kdf"] as? JsonValue.Obj ?: error("缺少恢复码参数")
    for (params in listOf(kdf, recoveryKdf)) require(params.num("iterations") == params.int("iterations")?.toDouble())
    val iterations = kdf.int("iterations") ?: throw JsonParseException("vault.kdf 缺少 iterations")
    val salt = kdf.str("salt") ?: throw JsonParseException("vault.kdf 缺少 salt")
    return VaultMeta(
        iterations = iterations,
        saltB64 = salt,
        wrappedKey = o.str("wrappedKey") ?: throw JsonParseException("vault 缺少 wrappedKey"),
        recoveryIterations = requireNotNull(recoveryKdf.int("iterations")),
        recoverySaltB64 = requireNotNull(recoveryKdf.str("salt")),
        wrappedKeyRecovery = requireNotNull(recovery.str("wrappedKey"))
    )
}
