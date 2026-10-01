package com.timetrace.feature.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.timetrace.core.data.backup.EntityJson
import com.timetrace.core.data.backup.JsonValue
import com.timetrace.core.data.local.TimeTraceDatabase
import com.timetrace.core.data.local.entity.FolderEntity
import com.timetrace.core.data.local.entity.FocusSessionEntity
import com.timetrace.core.data.local.entity.NoteTagCrossRef
import com.timetrace.core.data.local.entity.TodoTagCrossRef
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.sync.CloudFiles
import com.timetrace.core.data.util.Ids
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val KIND_TAGS = "tags"
private const val KIND_NOTES = "notes"
private const val KIND_TODOS = "todos"
private const val KIND_FOCUS = "focus"
private const val KIND_FOLDERS = "folders"

/**
 * Hard ceiling on requests in a single run. 坚果云 allows 600 per 30 minutes; stopping at
 * 500 leaves room for the next run instead of walking into a 429 half-way through.
 */
private const val MAX_REQUESTS_PER_RUN = 500

/** Where the data lives inside the WebDAV account. */
object CloudLayout {
    fun tags(folder: String) = folder + "/tags.json"
    fun notes(folder: String) = folder + "/notes.json"
    fun todos(folder: String) = folder + "/todos.json"
    fun focus(folder: String) = folder + "/focus.json"
    fun folders(folder: String) = folder + "/folders.json"
    fun manifest(folder: String) = folder + "/manifest.json"
}

/** What one manual run did, so the UI can report something concrete. */
data class SyncReport(
    val uploaded: Int = 0,
    val downloaded: Int = 0,
    val conflicts: Int = 0,
    /** Rows removed locally because the other side no longer had them. */
    val removed: Int = 0,
    val requests: Int = 0
) {
    val total: Int get() = uploaded + downloaded + removed

    fun describe(): String = if (total == 0 && conflicts == 0) {
        "已是最新，无需同步"
    } else {
        "上传 " + uploaded + " · 下载 " + downloaded + " · 删除 " + removed +
            " · 冲突副本 " + conflicts
    }
}

/** The minimum a merge decision needs to know, whatever the row's type. */
internal data class RowState(
    val updatedAt: Long,
    val isDeleted: Boolean,
    val lastSyncedAt: Long?,
    val isDirty: Boolean
)

/** Visible for tests: the merge rule is the part that must not regress. */
internal enum class Decision { NOTHING, PUSH, PULL, CONFLICT, REMOTE_GONE }

internal fun decide(
    local: RowState,
    remote: RowState?,
    /**
     * Whether the cloud's *file* was readable. When the whole manifest is missing the
     * account has been reset or the files were removed — that must not be read as
     * "everything was deleted", or losing the cloud copy would wipe the local library
     * too. Only an existing file that lacks a row means a real remote deletion.
     */
    cloudAuthoritative: Boolean = true
): Decision {
    if (remote == null) {
        if (!cloudAuthoritative) return Decision.PUSH
        // Absent upstream. Deletions travel as tombstones, so a row that never synced is
        // simply new here; one that had synced was hard-deleted (trash purged) elsewhere.
        return if (local.lastSyncedAt != null) Decision.REMOTE_GONE else Decision.PUSH
    }
    val localChanged = local.isDirty
    val remoteChanged = local.lastSyncedAt == null || remote.updatedAt > local.lastSyncedAt
    return when {
        !localChanged && !remoteChanged -> Decision.NOTHING
        // Both sides moved: never overwrite. Keep the local row and park the remote
        // version next to it as a named conflict copy.
        localChanged && remoteChanged -> Decision.CONFLICT
        localChanged -> Decision.PUSH
        else -> Decision.PULL
    }
}

private data class KindResult(
    val count: Int,
    val updatedAt: Long,
    val uploaded: Int = 0,
    val downloaded: Int = 0,
    val conflicts: Int = 0,
    val removed: Int = 0
) {
    val changed: Boolean get() = uploaded + downloaded + conflicts + removed > 0
}

/**
 * Manual 坚果云 sync.
 *
 * Three-way, driven by the per-row bookkeeping the schema already carried: updatedAt says
 * what the cloud has, lastSyncedAt says what this device last agreed with, and isDirty
 * says whether the user touched it since. Nothing here runs on a schedule — the design
 * doc asks for manual only, and an unattended loop against a rate-limited WebDAV account
 * is the fastest way to get throttled.
 *
 * Tags are merged last-write-wins on updatedAt instead, because the tags table has no
 * isDirty/lastSyncedAt columns. That is adequate: a tag is a name and a colour, and a
 * deleted tag stays in the cloud file as a tombstone rather than disappearing.
 */
class SyncRepository(
    private val settings: SettingsRepository,
    private val database: TimeTraceDatabase,
    private val context: Context
) {

    /** Builds a client from the stored credentials, or explains exactly what is missing. */
    private suspend fun client(): WebDavClient {
        val prefs = settings.settings.first()
        if (prefs.syncAccount.isBlank()) {
            throw WebDavException("还没有填写坚果云账号")
        }
        val password = settings.syncPassword()
            ?: throw WebDavException("还没有设置应用密码（坚果云 → 账户信息 → 安全选项 → 添加应用密码）")
        return WebDavClient(prefs.syncUrl, prefs.syncAccount, password)
    }

    /** Verifies the address, account and application password against the real server. */
    suspend fun testConnection(): String = client().checkConnection()

    /**
     * 设置 · 仅 Wi-Fi 同步. An unknown network counts as "allowed": refusing to sync
     * because the platform could not answer would be worse than syncing on mobile data.
     */
    private fun onWifi(): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    suspend fun syncNow(): SyncReport {
        val prefs = settings.settings.first()
        if (prefs.wifiOnlySync && !onWifi()) {
            throw WebDavException("已开启「仅 Wi-Fi 同步」，当前不是 Wi-Fi 网络")
        }
        val client = client()
        val folder = prefs.syncFolder
        val lastSync = prefs.lastSyncAt
        val startedAt = System.currentTimeMillis()
        val suffix = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(startedAt))

        client.ensureCollection(folder)

        val manifest = client.read(CloudLayout.manifest(folder))
            ?.let { runCatching { CloudFiles.decodeManifest(it) }.getOrNull() }

        // A kind only needs downloading when the cloud copy moved since this device last
        // looked. On a first sync (no manifest, no lastSyncAt) everything comes down.
        // No manifest at all means an empty or reset account, not a mass deletion.
        val cloudAuthoritative = manifest != null

        fun needsDownload(kind: String): Boolean {
            if (manifest == null || lastSync == null) return true
            val summary = manifest.kinds[kind] ?: return true
            return summary.updatedAt > lastSync
        }

        fun guard() {
            if (client.requestCount > MAX_REQUESTS_PER_RUN) {
                throw WebDavException(
                    "本次同步请求过多（已 " + client.requestCount + " 次），已停止以免触发坚果云限流"
                )
            }
        }

        val tags = syncTags(client, folder, needsDownload(KIND_TAGS), startedAt)
        guard()
        val notes = syncNotes(
            client, folder, needsDownload(KIND_NOTES), startedAt, suffix,
            cloudAuthoritative
        )
        guard()
        val todos = syncTodos(
            client, folder, needsDownload(KIND_TODOS), startedAt, suffix,
            cloudAuthoritative
        )
        guard()
        val focus = syncFocus(
            client, folder, needsDownload(KIND_FOCUS), startedAt,
            cloudAuthoritative
        )
        guard()
        val folders = syncFolders(
            client, folder, needsDownload(KIND_FOLDERS), startedAt, suffix,
            cloudAuthoritative
        )

        client.write(
            CloudLayout.manifest(folder),
            CloudFiles.encodeManifest(
                mapOf(
                    KIND_TAGS to CloudFiles.KindSummary(tags.count, tags.updatedAt),
                    KIND_NOTES to CloudFiles.KindSummary(notes.count, notes.updatedAt),
                    KIND_TODOS to CloudFiles.KindSummary(todos.count, todos.updatedAt),
                    KIND_FOCUS to CloudFiles.KindSummary(focus.count, focus.updatedAt),
                    KIND_FOLDERS to CloudFiles.KindSummary(folders.count, folders.updatedAt)
                ),
                startedAt
            )
        )
        settings.setLastSyncAt(startedAt)

        return SyncReport(
            uploaded = tags.uploaded + notes.uploaded + todos.uploaded + focus.uploaded +
                folders.uploaded,
            downloaded = tags.downloaded + notes.downloaded + todos.downloaded +
                focus.downloaded + folders.downloaded,
            conflicts = tags.conflicts + notes.conflicts + todos.conflicts + focus.conflicts +
                folders.conflicts,
            removed = tags.removed + notes.removed + todos.removed + focus.removed +
                folders.removed,
            requests = client.requestCount
        )
    }

    // ---- tags ----------------------------------------------------------------------

    private suspend fun syncTags(
        client: WebDavClient,
        folder: String,
        download: Boolean,
        generatedAt: Long
    ): KindResult {
        val tagDao = database.tagDao()
        val local = tagDao.allIncludingDeleted()
        val remote = if (download) readKind(client, folder, KIND_TAGS) { EntityJson.tagFromObj(it) } else null
        val remoteById = remote?.associateBy { it.id }.orEmpty()
        val localById = local.associateBy { it.id }
        val now = System.currentTimeMillis()

        var downloaded = 0
        var uploaded = 0

        for (row in local) {
            val other = remoteById[row.id]
            if (other != null && other.updatedAt > row.updatedAt) {
                tagDao.upsert(other)
                downloaded++
            }
        }
        for (row in remote.orEmpty()) {
            if (!localById.containsKey(row.id)) {
                tagDao.upsert(row)
                downloaded++
            }
        }
        // Anything local the cloud has not seen yet has to go up — on a first sync that
        // is every tag. When the download was skipped we cannot know what the cloud
        // holds, so we count nothing and leave the file alone.
        if (download) {
            for (row in local) {
                if (!remoteById.containsKey(row.id)) uploaded++
            }
        }

        val finalRows = tagDao.allIncludingDeleted()
        val remoteMissing = download && remote == null
        if (downloaded > 0 || uploaded > 0 || remoteMissing) {
            client.write(
                CloudLayout.tags(folder),
                CloudFiles.encode(KIND_TAGS, finalRows.map { EntityJson.tagToJson(it) }, generatedAt)
            )
        }
        return KindResult(
            count = finalRows.size,
            updatedAt = finalRows.maxOfOrNull { it.updatedAt } ?: 0L,
            uploaded = uploaded,
            downloaded = downloaded
        )
    }

    // ---- notes ---------------------------------------------------------------------

    private suspend fun syncNotes(
        client: WebDavClient,
        folder: String,
        download: Boolean,
        generatedAt: Long,
        suffix: String,
        cloudAuthoritative: Boolean
    ): KindResult {
        val noteDao = database.noteDao()
        val tagDao = database.tagDao()

        val localRows = noteDao.allWithTags()
        val localById = localRows.associateBy { it.note.id }
        val remoteRows = if (download) {
            readKind(client, folder, KIND_NOTES) { EntityJson.noteFromObj(it) }
        } else {
            null
        }
        val remoteById = remoteRows?.associateBy { it.first.id }.orEmpty()

        val decisions = LinkedHashMap<String, Decision>()
        if (download) {
            val authoritative = cloudAuthoritative && remoteRows != null
            for (row in localRows) {
                val entity = row.note
                val other = remoteById[entity.id]?.first
                decisions[entity.id] = decide(
                    RowState(entity.updatedAt, entity.isDeleted, entity.lastSyncedAt, entity.isDirty),
                    other?.let { RowState(it.updatedAt, it.isDeleted, null, false) },
                    authoritative
                )
            }
            for (row in remoteRows.orEmpty()) {
                if (!localById.containsKey(row.first.id)) decisions[row.first.id] = Decision.PULL
            }
        } else {
            // The cloud has not moved since this device last looked, so the only work is
            // pushing local edits. Skipping the fetch must never be read as "the rows are
            // gone" — that would delete the whole library the first time a download was
            // skipped, which is exactly what happened before this guard existed.
            for (row in localRows) {
                if (row.note.isDirty) decisions[row.note.id] = Decision.PUSH
            }
        }

        var uploaded = 0
        var downloaded = 0
        var conflicts = 0
        var removed = 0
        val now = System.currentTimeMillis()

        for ((id, decision) in decisions) {
            when (decision) {
                Decision.NOTHING -> Unit

                Decision.PUSH, Decision.CONFLICT -> {
                    val localRow = localById[id]
                    if (localRow == null) continue
                    if (decision == Decision.CONFLICT) {
                        val (remoteEntity, remoteTagIds) = remoteById[id] ?: continue
                        val copy = remoteEntity.copy(
                            id = Ids.newId(),
                            title = conflictTitle(remoteEntity.title, suffix),
                            createdAt = now,
                            updatedAt = now,
                            isDeleted = false,
                            deletedAt = null,
                            remoteEtag = null,
                            lastSyncedAt = null,
                            isDirty = true
                        )
                        noteDao.upsert(copy)
                        remoteTagIds.forEach { tagId ->
                            tagDao.linkNoteTag(NoteTagCrossRef(noteId = copy.id, tagId = tagId))
                        }
                        conflicts++
                    }
                    noteDao.upsert(
                        localRow.note.copy(
                            remoteEtag = null,
                            lastSyncedAt = syncStamp(now, localRow.note.updatedAt),
                            isDirty = false
                        )
                    )
                    uploaded++
                }

                Decision.PULL -> {
                    val (entity, tagIds) = remoteById[id] ?: continue
                    noteDao.upsert(
                        entity.copy(
                            remoteEtag = null,
                            lastSyncedAt = syncStamp(now, entity.updatedAt),
                            isDirty = false
                        )
                    )
                    tagDao.clearNoteTags(id)
                    tagIds.forEach { tagId -> tagDao.linkNoteTag(NoteTagCrossRef(noteId = id, tagId = tagId)) }
                    downloaded++
                }

                Decision.REMOTE_GONE -> {
                    noteDao.softDelete(id, now)
                    noteDao.markSynced(id, null, now)
                    removed++
                }
            }
        }

        val finalRows = noteDao.allWithTags()
        val remoteMissing = download && remoteRows == null
        if (uploaded + downloaded + conflicts + removed > 0 || remoteMissing) {
            client.write(
                CloudLayout.notes(folder),
                CloudFiles.encode(
                    KIND_NOTES,
                    finalRows.map { EntityJson.noteToJson(it.note, it.tags.map { tag -> tag.id }) },
                    generatedAt
                )
            )
            // The file now mirrors this device exactly, so nothing in it is pending any
            // more — including conflict copies, which are deliberately born dirty.
            finalRows.forEach { row ->
                if (row.note.isDirty || row.note.lastSyncedAt == null) {
                    noteDao.markSynced(row.note.id, null, syncStamp(now, row.note.updatedAt))
                }
            }
        }
        return KindResult(
            count = finalRows.size,
            updatedAt = finalRows.maxOfOrNull { it.note.updatedAt } ?: 0L,
            uploaded = uploaded,
            downloaded = downloaded,
            conflicts = conflicts,
            removed = removed
        )
    }

    // ---- todos ---------------------------------------------------------------------

    private suspend fun syncTodos(
        client: WebDavClient,
        folder: String,
        download: Boolean,
        generatedAt: Long,
        suffix: String,
        cloudAuthoritative: Boolean
    ): KindResult {
        val todoDao = database.todoDao()
        val tagDao = database.tagDao()

        val localRows = todoDao.allWithTags()
        val localById = localRows.associateBy { it.todo.id }
        val remoteRows = if (download) {
            readKind(client, folder, KIND_TODOS) { EntityJson.todoFromObj(it) }
        } else {
            null
        }
        val remoteById = remoteRows?.associateBy { it.first.id }.orEmpty()

        val decisions = LinkedHashMap<String, Decision>()
        if (download) {
            val authoritative = cloudAuthoritative && remoteRows != null
            for (row in localRows) {
                val entity = row.todo
                val other = remoteById[entity.id]?.first
                decisions[entity.id] = decide(
                    RowState(entity.updatedAt, entity.isDeleted, entity.lastSyncedAt, entity.isDirty),
                    other?.let { RowState(it.updatedAt, it.isDeleted, null, false) },
                    authoritative
                )
            }
            for (row in remoteRows.orEmpty()) {
                if (!localById.containsKey(row.first.id)) decisions[row.first.id] = Decision.PULL
            }
        } else {
            // See syncNotes: a skipped download is not a deletion.
            for (row in localRows) {
                if (row.todo.isDirty) decisions[row.todo.id] = Decision.PUSH
            }
        }

        var uploaded = 0
        var downloaded = 0
        var conflicts = 0
        var removed = 0
        val now = System.currentTimeMillis()

        for ((id, decision) in decisions) {
            when (decision) {
                Decision.NOTHING -> Unit

                Decision.PUSH, Decision.CONFLICT -> {
                    val localRow = localById[id]
                    if (localRow == null) continue
                    if (decision == Decision.CONFLICT) {
                        val (remoteEntity, remoteTagIds) = remoteById[id] ?: continue
                        val copy = remoteEntity.copy(
                            id = Ids.newId(),
                            title = conflictTitle(remoteEntity.title, suffix),
                            createdAt = now,
                            updatedAt = now,
                            isDeleted = false,
                            deletedAt = null,
                            remoteEtag = null,
                            lastSyncedAt = null,
                            isDirty = true
                        )
                        todoDao.upsert(copy)
                        remoteTagIds.forEach { tagId ->
                            tagDao.linkTodoTag(TodoTagCrossRef(todoId = copy.id, tagId = tagId))
                        }
                        conflicts++
                    }
                    todoDao.upsert(
                        localRow.todo.copy(
                            remoteEtag = null,
                            lastSyncedAt = syncStamp(now, localRow.todo.updatedAt),
                            isDirty = false
                        )
                    )
                    uploaded++
                }

                Decision.PULL -> {
                    val (entity, tagIds) = remoteById[id] ?: continue
                    todoDao.upsert(
                        entity.copy(
                            remoteEtag = null,
                            lastSyncedAt = syncStamp(now, entity.updatedAt),
                            isDirty = false
                        )
                    )
                    tagDao.clearTodoTags(id)
                    tagIds.forEach { tagId -> tagDao.linkTodoTag(TodoTagCrossRef(todoId = id, tagId = tagId)) }
                    downloaded++
                }

                Decision.REMOTE_GONE -> {
                    // Keep the platform side in step: a reminder for a row that no longer
                    // exists would fire forever.
                    database.todoDao().softDelete(id, now)
                    database.todoDao().markSynced(id, null, now)
                    removed++
                }
            }
        }

        val finalRows = todoDao.allWithTags()
        val remoteMissing = download && remoteRows == null
        if (uploaded + downloaded + conflicts + removed > 0 || remoteMissing) {
            client.write(
                CloudLayout.todos(folder),
                CloudFiles.encode(
                    KIND_TODOS,
                    finalRows.map { EntityJson.todoToJson(it.todo, it.tags.map { tag -> tag.id }) },
                    generatedAt
                )
            )
            finalRows.forEach { row ->
                if (row.todo.isDirty || row.todo.lastSyncedAt == null) {
                    todoDao.markSynced(row.todo.id, null, syncStamp(now, row.todo.updatedAt))
                }
            }
        }
        return KindResult(
            count = finalRows.size,
            updatedAt = finalRows.maxOfOrNull { it.todo.updatedAt } ?: 0L,
            uploaded = uploaded,
            downloaded = downloaded,
            conflicts = conflicts,
            removed = removed
        )
    }

    // ---- focus sessions ------------------------------------------------------------

    private suspend fun syncFocus(
        client: WebDavClient,
        folder: String,
        download: Boolean,
        generatedAt: Long,
        cloudAuthoritative: Boolean
    ): KindResult {
        val focusDao = database.focusDao()
        val local = focusDao.all()
        val localById = local.associateBy { it.id }
        val remote = if (download) {
            readKind(client, folder, KIND_FOCUS) { EntityJson.focusFromObj(it) }
        } else {
            null
        }
        val remoteById = remote?.associateBy { it.id }.orEmpty()

        val decisions = LinkedHashMap<String, Decision>()
        if (download) {
            val authoritative = cloudAuthoritative && remote != null
            for (entity in local) {
                val other = remoteById[entity.id]
                decisions[entity.id] = decide(
                    RowState(entity.updatedAt, entity.isDeleted, entity.lastSyncedAt, entity.isDirty),
                    other?.let { RowState(it.updatedAt, it.isDeleted, null, false) },
                    authoritative
                )
            }
            for (entity in remote.orEmpty()) {
                if (!localById.containsKey(entity.id)) decisions[entity.id] = Decision.PULL
            }
        } else {
            // See syncNotes: a skipped download is not a deletion.
            for (entity in local) {
                if (entity.isDirty) decisions[entity.id] = Decision.PUSH
            }
        }

        var uploaded = 0
        var downloaded = 0
        var conflicts = 0
        var removed = 0
        val now = System.currentTimeMillis()
        val extras = ArrayList<FocusSessionEntity>()

        for ((id, decision) in decisions) {
            when (decision) {
                Decision.NOTHING -> Unit

                Decision.PUSH, Decision.CONFLICT -> {
                    val localEntity = localById[id] ?: continue
                    if (decision == Decision.CONFLICT) {
                        val remoteEntity = remoteById[id] ?: continue
                        extras.add(
                            remoteEntity.copy(
                                id = Ids.newId(),
                                createdAt = now,
                                updatedAt = now,
                                remoteEtag = null,
                                lastSyncedAt = null,
                                isDirty = true
                            )
                        )
                        conflicts++
                    }
                    focusDao.upsert(
                        localEntity.copy(
                            remoteEtag = null,
                            lastSyncedAt = syncStamp(now, localEntity.updatedAt),
                            isDirty = false
                        )
                    )
                    uploaded++
                }

                Decision.PULL -> {
                    val entity = remoteById[id] ?: continue
                    focusDao.upsert(
                        entity.copy(
                            remoteEtag = null,
                            lastSyncedAt = syncStamp(now, entity.updatedAt),
                            isDirty = false
                        )
                    )
                    downloaded++
                }

                Decision.REMOTE_GONE -> {
                    focusDao.delete(id)
                    removed++
                }
            }
        }
        extras.forEach { focusDao.upsert(it) }

        val finalRows = focusDao.all()
        val remoteMissing = download && remote == null
        if (uploaded + downloaded + conflicts + removed > 0 || remoteMissing) {
            client.write(
                CloudLayout.focus(folder),
                CloudFiles.encode(KIND_FOCUS, finalRows.map { EntityJson.focusToJson(it) }, generatedAt)
            )
            finalRows.forEach { row ->
                if (row.isDirty || row.lastSyncedAt == null) {
                    focusDao.markSynced(row.id, null, syncStamp(now, row.updatedAt))
                }
            }
        }
        return KindResult(
            count = finalRows.size,
            updatedAt = finalRows.maxOfOrNull { it.updatedAt } ?: 0L,
            uploaded = uploaded,
            downloaded = downloaded,
            conflicts = conflicts,
            removed = removed
        )
    }

    // ---- folders -------------------------------------------------------------------

    private suspend fun syncFolders(
        client: WebDavClient,
        folder: String,
        download: Boolean,
        generatedAt: Long,
        suffix: String,
        cloudAuthoritative: Boolean
    ): KindResult {
        val folderDao = database.folderDao()
        val local = folderDao.allIncludingDeleted()
        val localById = local.associateBy { it.id }
        val remote = if (download) {
            readKind(client, folder, KIND_FOLDERS) { EntityJson.folderFromObj(it) }
        } else {
            null
        }
        val remoteById = remote?.associateBy { it.id }.orEmpty()

        val decisions = LinkedHashMap<String, Decision>()
        if (download) {
            val authoritative = cloudAuthoritative && remote != null
            for (entity in local) {
                val other = remoteById[entity.id]
                decisions[entity.id] = decide(
                    RowState(entity.updatedAt, entity.isDeleted, entity.lastSyncedAt, entity.isDirty),
                    other?.let { RowState(it.updatedAt, it.isDeleted, null, false) },
                    authoritative
                )
            }
            for (entity in remote.orEmpty()) {
                if (!localById.containsKey(entity.id)) decisions[entity.id] = Decision.PULL
            }
        } else {
            // See syncNotes: a skipped download is not a deletion.
            for (entity in local) {
                if (entity.isDirty) decisions[entity.id] = Decision.PUSH
            }
        }

        var uploaded = 0
        var downloaded = 0
        var conflicts = 0
        var removed = 0
        val now = System.currentTimeMillis()
        val extras = ArrayList<FolderEntity>()

        for ((id, decision) in decisions) {
            when (decision) {
                Decision.NOTHING -> Unit

                Decision.PUSH, Decision.CONFLICT -> {
                    val localEntity = localById[id] ?: continue
                    if (decision == Decision.CONFLICT) {
                        val remoteEntity = remoteById[id] ?: continue
                        extras.add(
                            remoteEntity.copy(
                                id = Ids.newId(),
                                name = conflictTitle(remoteEntity.name, suffix),
                                sortOrder = remoteEntity.sortOrder + 1,
                                createdAt = now,
                                updatedAt = now,
                                remoteEtag = null,
                                lastSyncedAt = null,
                                isDirty = true
                            )
                        )
                        conflicts++
                    }
                    folderDao.upsert(
                        localEntity.copy(
                            remoteEtag = null,
                            lastSyncedAt = syncStamp(now, localEntity.updatedAt),
                            isDirty = false
                        )
                    )
                    uploaded++
                }

                Decision.PULL -> {
                    val entity = remoteById[id] ?: continue
                    folderDao.upsert(
                        entity.copy(
                            remoteEtag = null,
                            lastSyncedAt = syncStamp(now, entity.updatedAt),
                            isDirty = false
                        )
                    )
                    downloaded++
                }

                Decision.REMOTE_GONE -> {
                    // Take the memos with it, exactly as a local delete does.
                    database.noteDao().unfileFolder(id, now)
                    folderDao.softDelete(id, now)
                    folderDao.markSynced(id, null, now)
                    removed++
                }
            }
        }
        extras.forEach { folderDao.upsert(it) }

        val finalRows = folderDao.allIncludingDeleted()
        val remoteMissing = download && remote == null
        if (uploaded + downloaded + conflicts + removed > 0 || remoteMissing) {
            client.write(
                CloudLayout.folders(folder),
                CloudFiles.encode(
                    KIND_FOLDERS,
                    finalRows.map { EntityJson.folderToJson(it) },
                    generatedAt
                )
            )
            finalRows.forEach { row ->
                if (row.isDirty || row.lastSyncedAt == null) {
                    folderDao.markSynced(row.id, null, syncStamp(now, row.updatedAt))
                }
            }
        }
        return KindResult(
            count = finalRows.size,
            updatedAt = finalRows.maxOfOrNull { it.updatedAt } ?: 0L,
            uploaded = uploaded,
            downloaded = downloaded,
            conflicts = conflicts,
            removed = removed
        )
    }

    // ---- shared --------------------------------------------------------------------

    private suspend fun <T> readKind(
        client: WebDavClient,
        folder: String,
        kind: String,
        parse: (JsonValue.Obj) -> T
    ): List<T>? {
        val path = when (kind) {
            KIND_TAGS -> CloudLayout.tags(folder)
            KIND_NOTES -> CloudLayout.notes(folder)
            KIND_TODOS -> CloudLayout.todos(folder)
            KIND_FOLDERS -> CloudLayout.folders(folder)
            else -> CloudLayout.focus(folder)
        }
        val text = client.read(path) ?: return null
        return CloudFiles.decode(text).map(parse)
    }
}

/**
 * The moment a row is agreed with the cloud.
 *
 * Not plain wall-clock now: a row can legitimately carry a timestamp in the future (an
 * imported backup, or a device with a fast clock), and comparing remote.updatedAt against
 * a smaller lastSyncedAt would then report "the cloud changed" on every single run and
 * re-download the row forever.
 */
private fun syncStamp(now: Long, rowUpdatedAt: Long): Long = maxOf(now, rowUpdatedAt)

/** "标题 (冲突副本 2026-10-01 10:30)" — the design doc's naming, never an overwrite. */
private fun conflictTitle(title: String, suffix: String): String =
    (title.ifBlank { "无标题" }) + " (冲突副本 " + suffix + ")"
