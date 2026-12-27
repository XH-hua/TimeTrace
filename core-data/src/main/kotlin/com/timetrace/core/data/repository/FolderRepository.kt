package com.timetrace.core.data.repository

import com.timetrace.core.data.local.dao.FolderDao
import com.timetrace.core.data.local.dao.NoteDao
import com.timetrace.core.data.local.entity.FolderEntity
import com.timetrace.core.data.local.entity.toDomain
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.util.Ids
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest

/**
 * Folders are single-level and a memo belongs to at most one of them, which keeps "move"
 * a single choice instead of a multi-select. Tags remain the cross-cutting axis.
 */
class FolderRepository(
    private val folderDao: FolderDao,
    private val noteDao: NoteDao
) {

    fun observeAll(): Flow<List<Folder>> =
        folderDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeNoteCounts(): Flow<Map<String, Int>> =
        observeAll().flatMapLatest { folders ->
            if (folders.isEmpty()) kotlinx.coroutines.flow.flowOf(emptyMap())
            else combine(folders.map { folder -> noteDao.observeFolderNoteCount(folder.id) }) { counts ->
                folders.mapIndexed { index, folder -> folder.id to counts[index] }.toMap()
            }
        }

    suspend fun togglePinned(id: String) {
        val folders = all()
        val current = folders.firstOrNull { it.id == id } ?: return
        setPinned(id, current.sortOrder >= 0)
    }

    suspend fun setPinned(id: String, shouldPin: Boolean) {
        val folders = all()
        val current = folders.firstOrNull { it.id == id } ?: return
        val pinnedFolders = folders.filter { it.sortOrder < 0 }.sortedBy { it.sortOrder }
        val now = System.currentTimeMillis()
        if (!shouldPin) {
            if (current.sortOrder >= 0) return
            folderDao.setSortOrder(id, 0, now)
        } else {
            if (current.sortOrder < 0) return
            folderDao.setSortOrder(id, -(pinnedFolders.size + 1), now)
        }
    }

    suspend fun all(): List<Folder> = folderDao.all().map { it.toDomain() }

    suspend fun create(name: String, sortOrder: Int = 0): String {
        val now = System.currentTimeMillis()
        val id = Ids.newId()
        folderDao.upsert(
            FolderEntity(
                id = id,
                name = name.trim().ifBlank { "未命名文件夹" },
                sortOrder = sortOrder,
                createdAt = now,
                updatedAt = now,
                isDeleted = false,
                deletedAt = null,
                remoteEtag = null,
                lastSyncedAt = null,
                isDirty = true
            )
        )
        return id
    }

    suspend fun rename(id: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        folderDao.rename(id, trimmed, System.currentTimeMillis())
    }

    /** Soft-deletes the folder and returns its memos to 未分类. */
    suspend fun delete(id: String) {
        val now = System.currentTimeMillis()
        noteDao.unfileFolder(id, now)
        folderDao.softDelete(id, now)
    }
}
