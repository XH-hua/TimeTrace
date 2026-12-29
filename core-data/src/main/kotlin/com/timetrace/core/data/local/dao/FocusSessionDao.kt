package com.timetrace.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.timetrace.core.data.local.entity.FocusSessionEntity
import kotlinx.coroutines.flow.Flow

/** One row of the per-day focus aggregate used by the heat map. */
data class DailyFocusRow(
    val date: Long,
    val minutes: Int,
    val rounds: Int
)

@Dao
interface FocusSessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: FocusSessionEntity)

    @Query("SELECT * FROM focus_sessions WHERE isDeleted = 0 AND date = :date ORDER BY startAt DESC")
    fun observeByDate(date: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE isDeleted = 0 AND kind = 0 ORDER BY startAt DESC LIMIT :limit")
    fun observeRecentFocus(limit: Int): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE isDeleted = 0 AND date = :date ORDER BY startAt DESC")
    suspend fun sessionsOn(date: Long): List<FocusSessionEntity>

    @Query("SELECT COALESCE(SUM(actualMinutes), 0) FROM focus_sessions WHERE isDeleted = 0 AND kind = 0 AND date = :date")
    fun observeFocusMinutes(date: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM focus_sessions WHERE isDeleted = 0 AND kind = 0 AND completed = 1 AND date = :date")
    fun observeFocusRounds(date: Long): Flow<Int>

    @Query("SELECT COALESCE(SUM(actualMinutes), 0) FROM focus_sessions WHERE isDeleted = 0 AND kind = 0 AND date BETWEEN :from AND :to")
    fun observeFocusMinutesBetween(from: Long, to: Long): Flow<Int>

    @Query(
        """
        SELECT date, COALESCE(SUM(actualMinutes), 0) AS minutes, COUNT(*) AS rounds
        FROM focus_sessions
        WHERE isDeleted = 0 AND kind = 0 AND date BETWEEN :from AND :to
        GROUP BY date
        """
    )
    fun observeDailyFocus(from: Long, to: Long): Flow<List<DailyFocusRow>>

    @Query("SELECT DISTINCT date FROM focus_sessions WHERE isDeleted = 0 AND kind = 0")
    suspend fun focusDates(): List<Long>

    @Query("SELECT * FROM focus_sessions WHERE isDirty = 1")
    suspend fun dirtySessions(): List<FocusSessionEntity>

    /** Rows still waiting to be uploaded, for the pull-down sync banner. */
    @Query("SELECT COUNT(*) FROM focus_sessions WHERE isDirty = 1")
    fun observeDirtyCount(): Flow<Int>

    @Query("UPDATE focus_sessions SET isDirty = 0, lastSyncedAt = :now, remoteEtag = :etag WHERE id = :id")
    suspend fun markSynced(id: String, etag: String?, now: Long)

    @Query("UPDATE focus_sessions SET isDirty = 0, lastSyncedAt = :now, remoteEtag = NULL WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun confirmUpload(id: String, updatedAt: Long, now: Long)


    /** Everything, trash included. See NoteDao.allWithTags. */
    @Query("SELECT * FROM focus_sessions ORDER BY startAt ASC")
    suspend fun all(): List<FocusSessionEntity>

    // ---- restore -----------------------------------------------------------------

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<FocusSessionEntity>)

    /** Focus rounds never appear in the recycle bin, so a remote removal is final. */
    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun delete(id: String)
}
