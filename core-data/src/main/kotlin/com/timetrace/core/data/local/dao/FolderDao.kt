package com.timetrace.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.timetrace.core.data.local.entity.FolderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {

    @Query("SELECT * FROM folders WHERE isDeleted = 0 ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE isDeleted = 0 ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    suspend fun all(): List<FolderEntity>

    /** Everything, trash included: a backup that dropped the recycle bin would not be one. */
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, name COLLATE NOCASE ASC")
    suspend fun allIncludingDeleted(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id")
    suspend fun findById(id: String): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: FolderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(folders: List<FolderEntity>)

    @Query("UPDATE folders SET name = :name, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun rename(id: String, name: String, now: Long)

    @Query("UPDATE folders SET sortOrder = :sortOrder, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun setSortOrder(id: String, sortOrder: Int, now: Long)

    @Query("UPDATE folders SET isDeleted = 1, deletedAt = :now, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("UPDATE folders SET isDirty = 0, lastSyncedAt = :now, remoteEtag = :etag WHERE id = :id")
    suspend fun markSynced(id: String, etag: String?, now: Long)

    @Query("UPDATE folders SET isDirty = 0, lastSyncedAt = :now, remoteEtag = NULL WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun confirmUpload(id: String, updatedAt: Long, now: Long)


    @Query("SELECT * FROM folders WHERE isDirty = 1")
    suspend fun dirtyFolders(): List<FolderEntity>

    /** Rows still waiting to be uploaded, for the pull-down sync banner. */
    @Query("SELECT COUNT(*) FROM folders WHERE isDirty = 1")
    fun observeDirtyCount(): Flow<Int>

    // ---- restore -----------------------------------------------------------------

    @Query("DELETE FROM folders")
    suspend fun deleteAll()
}
