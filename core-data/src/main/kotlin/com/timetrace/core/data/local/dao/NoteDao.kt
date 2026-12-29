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
    @Query("SELECT * FROM notes WHERE isDeleted = 0 AND isArchived = 0 AND isPrivate = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun observeActiveByUpdated(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isDeleted = 0 AND isArchived = 0 AND isPrivate = 0 ORDER BY isPinned DESC, createdAt DESC")
    fun observeActiveByCreated(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isDeleted = 0 AND isArchived = 0 AND isPrivate = 0 ORDER BY isPinned DESC, title COLLATE NOCASE ASC")
    fun observeActiveByTitle(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isArchived = 1 AND isDeleted = 0 AND isPrivate = 0 ORDER BY updatedAt DESC")
    fun observeArchived(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE isDeleted = 1 AND isPrivate = 0 ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id AND isPrivate = 0")
    fun observeById(id: String): Flow<NoteWithTags?>

    /** Collision guard only. Public sync never reads private fields. */
    @Query("SELECT EXISTS (SELECT 1 FROM notes WHERE id = :id AND isPrivate = 1)")
    suspend fun hasPrivateId(id: String): Boolean

    @Query("SELECT * FROM notes WHERE id = :id AND isPrivate = 0")
    suspend fun findPublicEntity(id: String): NoteEntity?

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id AND isPrivate = 1")
    suspend fun findPrivate(id: String): NoteWithTags?

    @Query("SELECT COUNT(*) FROM notes WHERE isDeleted = 1 AND isPrivate = 0")
    fun observeTrashCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM notes WHERE folderId = :folderId AND isDeleted = 0 AND isArchived = 0 AND isPrivate = 0")
    fun observeFolderNoteCount(folderId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Transaction
    suspend fun savePublic(note: NoteEntity) {
        val old = findPublicEntity(note.id)
        check(!note.isPrivate && (old != null || !hasPrivateId(note.id)))
        upsert(note.copy(lastSyncedAt = old?.lastSyncedAt, reminderAt = old?.reminderAt ?: note.reminderAt))
    }

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id AND isPrivate = 0")
    suspend fun findPublic(id: String): NoteWithTags?

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :now, isDirty = 1 WHERE id = :id AND isPrivate = 0")
    suspend fun setPinned(id: String, pinned: Boolean, now: Long)

    @Query("UPDATE notes SET isArchived = :archived, updatedAt = :now, isDirty = 1 WHERE id = :id AND isPrivate = 0")
    suspend fun setArchived(id: String, archived: Boolean, now: Long)

    /** Moves a memo into [folderId], or out of every folder when it is null. */
    @Query("UPDATE notes SET folderId = :folderId, updatedAt = :now, isDirty = 1 WHERE id = :id AND isPrivate = 0")
    suspend fun setFolder(id: String, folderId: String?, now: Long)

    /**
     * Returns every memo in a folder to 未分类. Called when the folder itself is deleted —
     * a memo pointing at a deleted folder would otherwise be reachable only under 全部.
     */
    @Query("UPDATE notes SET folderId = NULL, updatedAt = :now, isDirty = 1 WHERE folderId = :folderId")
    suspend fun unfileFolder(folderId: String, now: Long)

    @Query("UPDATE notes SET isDeleted = 1, deletedAt = :now, updatedAt = :now, isDirty = 1 WHERE id = :id AND isPrivate = 0")
    suspend fun softDelete(id: String, now: Long)

    @Query("UPDATE notes SET isDeleted = 0, deletedAt = NULL, updatedAt = :now, isDirty = 1 WHERE id = :id AND isPrivate = 0")
    suspend fun restore(id: String, now: Long)

    @Query("DELETE FROM notes WHERE id = :id AND isPrivate = 0")
    suspend fun hardDelete(id: String)

    /** Empties the **public** recycle bin; the private one has its own [emptyPrivateTrash]. */
    @Query("DELETE FROM notes WHERE isDeleted = 1 AND isPrivate = 0")
    suspend fun emptyTrash()

    /** Removes trash entries older than the retention window (see 设置 · 回收站自动清理). */
    @Query("DELETE FROM notes WHERE isDeleted = 1 AND deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTrashBefore(before: Long)

    @Transaction
    @Query(
        """
        SELECT * FROM notes
        WHERE isDeleted = 0
          AND isPrivate = 0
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
    @Query("SELECT * FROM notes WHERE isDeleted = 0 AND isPrivate = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun observeSearchable(): Flow<List<NoteWithTags>>

    @Query("SELECT * FROM notes WHERE isDirty = 1 AND isPrivate = 0")
    suspend fun dirtyNotes(): List<NoteEntity>

    /**
     * Rows still waiting to be uploaded, for the pull-down sync banner. Private memos are
     * excluded: they are deliberately kept off the cloud, so counting them would show a
     * number that can never reach zero.
     */
    @Query("SELECT COUNT(*) FROM notes WHERE isDirty = 1 AND isPrivate = 0")
    fun observeDirtyCount(): Flow<Int>

    // ---- 隐私备忘录 ---------------------------------------------------------------
    //
    // Everything above excludes isPrivate rows; these are the only queries that see them.
    // Private rows carry ciphertext in title/content, so only PrivateNoteRepository may
    // call these — it decrypts with the unlocked vault key and re-encrypts on the way in.

    /** Undeleted private memos, newest first. */
    @Transaction
    @Query("SELECT * FROM notes WHERE isPrivate = 1 AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun observePrivate(): Flow<List<NoteWithTags>>

    /** The private recycle bin. Kept out of the public one so a locked device never shows it. */
    @Transaction
    @Query("SELECT * FROM notes WHERE isPrivate = 1 AND isDeleted = 1 ORDER BY deletedAt DESC")
    fun observePrivateTrash(): Flow<List<NoteWithTags>>

    @Query("SELECT COUNT(*) FROM notes WHERE isPrivate = 1 AND isDeleted = 0")
    fun observePrivateCount(): Flow<Int>

    @Query("UPDATE notes SET isPinned = :pinned, updatedAt = :now, isDirty = 1 WHERE id = :id AND isPrivate = 1")
    suspend fun setPrivatePinned(id: String, pinned: Boolean, now: Long)

    @Query("UPDATE notes SET folderId = :folderId, updatedAt = :now, isDirty = 1 WHERE id = :id AND isPrivate = 1")
    suspend fun setPrivateFolder(id: String, folderId: String?, now: Long)

    /** Flips a row's private flag; the caller passes already encrypted/plaintext content. */
    @Query("UPDATE notes SET isPrivate = :isPrivate, title = :title, content = :content, updatedAt = :now, isDirty = 1, lastSyncedAt = NULL, remoteEtag = NULL WHERE id = :id AND isPrivate != :isPrivate")
    suspend fun setPrivate(id: String, isPrivate: Boolean, title: String, content: String, now: Long): Int

    @Query("UPDATE notes SET isDeleted = 1, deletedAt = :now, updatedAt = :now, isDirty = 1 WHERE id = :id AND isPrivate = 1")
    suspend fun softDeletePrivate(id: String, now: Long)

    @Query("UPDATE notes SET isDeleted = 0, deletedAt = NULL, updatedAt = :now, isDirty = 1 WHERE id = :id AND isPrivate = 1")
    suspend fun restorePrivate(id: String, now: Long)

    @Query("DELETE FROM notes WHERE id = :id AND isPrivate = 1")
    suspend fun hardDeletePrivate(id: String)

    @Query("DELETE FROM notes WHERE isPrivate = 1 AND isDeleted = 1")
    suspend fun emptyPrivateTrash()

    @Query("UPDATE notes SET isDirty = 0, lastSyncedAt = :now, remoteEtag = :etag WHERE id = :id AND isPrivate = 0")
    suspend fun markSynced(id: String, etag: String?, now: Long)

    /** Everything, trash included: a backup that dropped the recycle bin would not be one. */
    @Transaction
    @Query("SELECT * FROM notes ORDER BY createdAt ASC")
    suspend fun allWithTags(): List<NoteWithTags>

    @Transaction
    @Query("SELECT * FROM notes WHERE isPrivate = 0 ORDER BY createdAt ASC")
    suspend fun allPublicWithTags(): List<NoteWithTags>

    @Query("UPDATE notes SET isDirty = 0, lastSyncedAt = :now, remoteEtag = NULL WHERE id = :id AND updatedAt = :updatedAt AND isPrivate = 0")
    suspend fun confirmPublicUpload(id: String, updatedAt: Long, now: Long)

    // ---- restore -----------------------------------------------------------------

    @Query("DELETE FROM notes")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<NoteEntity>)
}
