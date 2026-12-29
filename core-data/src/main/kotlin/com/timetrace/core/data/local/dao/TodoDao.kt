package com.timetrace.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.timetrace.core.data.local.entity.TodoEntity
import com.timetrace.core.data.local.relation.TodoWithTags
import kotlinx.coroutines.flow.Flow

/** One row of the per-day todo aggregate used by the heat map. */
data class DailyTodoStatRow(
    val date: Long,
    val total: Int,
    val completed: Int
)

@Dao
interface TodoDao {

    @Transaction
    @Query("SELECT * FROM todos WHERE isDeleted = 0 AND date = :date ORDER BY isDone ASC, priority DESC, sortOrder ASC, createdAt ASC")
    fun observeByDate(date: Long): Flow<List<TodoWithTags>>

    @Transaction
    @Query("SELECT * FROM todos WHERE isDeleted = 0 AND date BETWEEN :from AND :to ORDER BY date ASC, isDone ASC, priority DESC, sortOrder ASC")
    fun observeRange(from: Long, to: Long): Flow<List<TodoWithTags>>

    @Transaction
    @Query("SELECT * FROM todos WHERE id = :id")
    fun observeById(id: String): Flow<TodoWithTags?>

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun findById(id: String): TodoEntity?

    @Query("SELECT * FROM todos WHERE id IN (:ids)")
    suspend fun byIds(ids: List<String>): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE isDeleted = 0 AND isDone = 0 ORDER BY date ASC, priority DESC, sortOrder ASC")
    suspend fun pendingTodos(): List<TodoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(todo: TodoEntity)

    @Query("UPDATE todos SET isDone = :done, doneAt = :doneAt, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun setDone(id: String, done: Boolean, doneAt: Long?, now: Long)

    @Query("UPDATE todos SET isDeleted = 1, deletedAt = :now, updatedAt = :now, reminderEnabled = 0, isDirty = 1 WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    @Query("UPDATE todos SET isDeleted = 0, deletedAt = NULL, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun restore(id: String, now: Long)

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM todos WHERE isDeleted = 1")
    suspend fun emptyTrash()

    /** Removes trash entries older than the retention window. See NoteDao.purgeTrashBefore. */
    @Query("DELETE FROM todos WHERE isDeleted = 1 AND deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun purgeTrashBefore(cutoff: Long)

    @Transaction
    @Query("SELECT * FROM todos WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<TodoWithTags>>

    @Transaction
    @Query(
        """
        SELECT * FROM todos
        WHERE isDeleted = 0
          AND (:t1 = '' OR title LIKE '%' || :t1 || '%' OR note LIKE '%' || :t1 || '%')
          AND (:t2 = '' OR title LIKE '%' || :t2 || '%' OR note LIKE '%' || :t2 || '%')
          AND (:t3 = '' OR title LIKE '%' || :t3 || '%' OR note LIKE '%' || :t3 || '%')
          AND (:t4 = '' OR title LIKE '%' || :t4 || '%' OR note LIKE '%' || :t4 || '%')
          AND (:tag = '' OR EXISTS (
            SELECT 1 FROM todo_tags tt
            INNER JOIN tags tg ON tg.id = tt.tagId
            WHERE tt.todoId = todos.id AND tg.name = :tag
          ))
        ORDER BY date DESC, isDone ASC
        LIMIT 200
        """
    )
    fun search(t1: String, t2: String, t3: String, t4: String, tag: String): Flow<List<TodoWithTags>>

    /**
     * Every live todo, for the in-memory pinyin search. See NoteDao.observeSearchable for
     * why letters cannot go through the SQL `search`.
     */
    @Transaction
    @Query("SELECT * FROM todos WHERE isDeleted = 0 ORDER BY date DESC, isDone ASC")
    fun observeSearchable(): Flow<List<TodoWithTags>>

    /** Todos that still owe the user a notification, used to rebuild alarms after boot. */
    @Query("SELECT * FROM todos WHERE reminderEnabled = 1 AND reminderAt IS NOT NULL AND isDone = 0 AND isDeleted = 0 ORDER BY reminderAt ASC")
    suspend fun pendingReminders(): List<TodoEntity>

    @Query("SELECT * FROM todos WHERE isDirty = 1")
    suspend fun dirtyTodos(): List<TodoEntity>

    /** Rows still waiting to be uploaded, for the pull-down sync banner. */
    @Query("SELECT COUNT(*) FROM todos WHERE isDirty = 1")
    fun observeDirtyCount(): Flow<Int>

    @Query("UPDATE todos SET isDirty = 0, lastSyncedAt = :now, remoteEtag = :etag WHERE id = :id")
    suspend fun markSynced(id: String, etag: String?, now: Long)

    @Query("UPDATE todos SET isDirty = 0, lastSyncedAt = :now, remoteEtag = NULL WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun confirmUpload(id: String, updatedAt: Long, now: Long)


    @Query("SELECT COUNT(*) FROM todos WHERE isDeleted = 0 AND isDone = 0 AND title = :title AND date = :date")
    suspend fun countPendingWithTitleOn(title: String, date: Long): Int

    @Query("UPDATE todos SET reminderEnabled = :enabled, reminderAt = :at, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun setReminder(id: String, enabled: Boolean, at: Long?, now: Long)

    @Query("UPDATE todos SET date = :date, updatedAt = :now, isDirty = 1 WHERE id = :id")
    suspend fun reschedule(id: String, date: Long, now: Long)

    @Query("SELECT COUNT(*) FROM todos WHERE isDeleted = 0 AND date = :date")
    fun observeCountByDate(date: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM todos WHERE isDeleted = 0 AND date = :date AND isDone = 1")
    fun observeDoneCountByDate(date: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM todos WHERE isDeleted = 0 AND date BETWEEN :from AND :to AND isDone = 1")
    fun observeDoneCountBetween(from: Long, to: Long): Flow<Int>

    @Query(
        """
        SELECT date,
               COUNT(*) AS total,
               SUM(CASE WHEN isDone = 1 THEN 1 ELSE 0 END) AS completed
        FROM todos
        WHERE isDeleted = 0 AND date BETWEEN :from AND :to
        GROUP BY date
        """
    )
    fun observeDailyTodoStats(from: Long, to: Long): Flow<List<DailyTodoStatRow>>

    @Query("SELECT date FROM todos WHERE isDeleted = 0 AND isDone = 1 AND doneAt IS NOT NULL GROUP BY date ORDER BY date DESC")
    suspend fun completedDates(): List<Long>

    /** Everything, trash included. See NoteDao.allWithTags. */
    @Transaction
    @Query("SELECT * FROM todos ORDER BY date ASC, createdAt ASC")
    suspend fun allWithTags(): List<TodoWithTags>

    // ---- restore -----------------------------------------------------------------

    @Query("DELETE FROM todos")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(todos: List<TodoEntity>)
}
