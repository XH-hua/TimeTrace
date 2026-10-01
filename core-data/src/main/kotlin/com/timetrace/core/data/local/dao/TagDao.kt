package com.timetrace.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.timetrace.core.data.local.entity.NoteTagCrossRef
import com.timetrace.core.data.local.entity.TagEntity
import com.timetrace.core.data.local.entity.TodoTagCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Query("SELECT * FROM tags WHERE isDeleted = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE isDeleted = 0 ORDER BY name COLLATE NOCASE ASC")
    suspend fun all(): List<TagEntity>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tag: TagEntity)

    @Query("UPDATE tags SET isDeleted = 1, deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("DELETE FROM note_tags WHERE noteId = :noteId")
    suspend fun clearNoteTags(noteId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkNoteTag(ref: NoteTagCrossRef)

    @Query("DELETE FROM todo_tags WHERE todoId = :todoId")
    suspend fun clearTodoTags(todoId: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkTodoTag(ref: TodoTagCrossRef)

    @Query("SELECT * FROM tags WHERE isDeleted = 0 AND name IN (:names)")
    suspend fun byNames(names: List<String>): List<TagEntity>

    /** Everything, trash included. See NoteDao.allWithTags. */
    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE ASC")
    suspend fun allIncludingDeleted(): List<TagEntity>

    // ---- restore -----------------------------------------------------------------

    @Query("DELETE FROM tags")
    suspend fun deleteAll()

    @Query("DELETE FROM note_tags")
    suspend fun deleteAllNoteTags()

    @Query("DELETE FROM todo_tags")
    suspend fun deleteAllTodoTags()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tags: List<TagEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNoteTags(refs: List<NoteTagCrossRef>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTodoTags(refs: List<TodoTagCrossRef>)
}
