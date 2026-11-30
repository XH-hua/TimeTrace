package com.timetrace.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.timetrace.core.data.local.entity.NoteEntity
import com.timetrace.core.data.local.relation.NoteWithTags
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Transaction
    @Query("SELECT * FROM notes WHERE isDeleted = 0 AND isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun observeActiveByUpdated(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isDeleted = 0 AND isArchived = 0 ORDER BY isPinned DESC, createdAt DESC")
    fun observeActiveByCreated(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isDeleted = 0 AND isArchived = 0 ORDER BY isPinned DESC, title COLLATE NOCASE ASC")
    fun observeActiveByTitle(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isArchived = 1 AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun observeArchived(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeById(id: String): Flow<NoteWithTags?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun findById(id: String): NoteEntity?

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun findWithTags(id: String): NoteWithTags?

    @Query("SELECT COUNT(*) FROM notes WHERE isDeleted = 1")
    fun observeTrashCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean, now: Long)

    @Query("UPDATE notes SET isArchived = :archived, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, now: Long)

    /** Moves a memo into [folderId], or out of every folder when it is null. */
    @Query("UPDATE notes SET folderId = :folderId, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun setFolder(id: String, folderId: String?, now: Long)

    /**
     * Returns every memo in a folder to 未分类. Called when the folder itself is deleted —
     * a memo pointing at a deleted folder would otherwise be reachable only under 全部.
     */
    @Query("UPDATE notes SET folderId = NULL, updatedAt = :now, isDirty = 1 WHERE folderId = :folderId")
    suspend fun unfileFolder(folderId: String, now: Long)

    @Query("UPDATE notes SET isDeleted = 1, deletedAt = :now, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("UPDATE notes SET isDeleted = 0, deletedAt = NULL, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun restore(id: String, now: Long)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM notes WHERE isDeleted = 1")
    suspend fun emptyTrash()

    /** Removes trash entries older than the retention window (see 设置 · 回收站自动清理). */
    @Query("DELETE FROM notes WHERE isDeleted = 1 AND deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTrashBefore(before: Long)

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isDeleted = 0
          AND (:t1 = '' OR title LIKE '%' || :t1 || '%' OR content LIKE '%' || :t1 || '%')
          AND (:t2 = '' OR title LIKE '%' || :t2 || '%' OR content LIKE '%' || :t2 || '%')
          AND (:t3 = '' OR title LIKE '%' || :t3 || '%' OR content LIKE '%' || :t3 || '%')
          AND (:t4 = '' OR title LIKE '%' || :t4 || '%' OR content LIKE '%' || :t4 || '%')
          AND (:tag = '' OR EXISTS (
            SELECT 1 FROM note_tags nt
            INNER JOIN tags tg ON tg.id = nt.tagId
            WHERE nt.noteId = notes.id AND tg.name = :tag
          ))
        ORDER BY isPinned DESC, updatedAt DESC
        LIMIT 200
        """
    )
    fun search(t1: String, t2: String, t3: String, t4: String, tag: String): Flow<List<NoteWithTags>>

    /**
     * Every live memo, for the in-memory pinyin search. The SQL `search` above cannot see
     * pinyin, so a query containing letters has to filter here instead; the ordering is
     * the same as that query's so the two paths return comparable lists.
     */
    @Transaction
    @Query("SELECT * FROM notes WHERE isDeleted = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun observeSearchable(): Flow<List<NoteWithTags>>

    @Query("SELECT * FROM notes WHERE isDirty = 1")
    suspend fun dirtyNotes(): List<NoteEntity>

    @Query("UPDATE notes SET isDirty = 0, lastSyncedAt = :now, remoteEtag = :etag WHERE id = :id")
    suspend fun markSynced(id: String, etag: String?, now: Long)

    /** Everything, trash included: a backup that dropped the recycle bin would not be one. */
    @Transaction
    @Query("SELECT * FROM notes ORDER BY createdAt ASC")
    suspend fun allWithTags(): List<NoteWithTags>

    // ---- restore -----------------------------------------------------------------

    @Query("DELETE FROM notes")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<NoteEntity>)
}
