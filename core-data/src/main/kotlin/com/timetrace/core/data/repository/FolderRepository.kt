package com.timetrace.core.data.repository

import com.timetrace.core.data.local.dao.FolderDao
import com.timetrace.core.data.local.dao.NoteDao
import com.timetrace.core.data.local.entity.FolderEntity
import com.timetrace.core.data.local.entity.toDomain
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.util.Ids
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
