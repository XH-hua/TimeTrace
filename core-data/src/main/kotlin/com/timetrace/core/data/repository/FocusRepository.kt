package com.timetrace.core.data.repository

import com.timetrace.core.data.local.dao.DailyFocusRow
import com.timetrace.core.data.local.dao.FocusSessionDao
import com.timetrace.core.data.local.dao.TodoDao
import com.timetrace.core.data.local.entity.toDomain
import com.timetrace.core.data.local.entity.toEntity
import com.timetrace.core.data.model.FocusSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Single source of truth for pomodoro records. */
class FocusRepository(
    private val focusDao: FocusSessionDao,
    private val todoDao: TodoDao
) {

    fun observeByDate(date: Long): Flow<List<FocusSession>> =
        focusDao.observeByDate(date).mapRowsWithTitles(todoDao)

    fun observeRecentFocus(limit: Int = 100): Flow<List<FocusSession>> =
        focusDao.observeRecentFocus(limit.coerceIn(1, 500)).mapRowsWithTitles(todoDao)

    private fun Flow<List<com.timetrace.core.data.local.entity.FocusSessionEntity>>.mapRowsWithTitles(
        todoDao: TodoDao
    ): Flow<List<FocusSession>> = map { rows ->
            val titles = rows.mapNotNull { it.todoId }.distinct()
                .let { ids -> if (ids.isEmpty()) emptyList() else todoDao.byIds(ids) }
                .associate { it.id to it.title }
            rows.map { it.toDomain(it.todoId?.let { id -> titles[id] }) }
        }

    suspend fun record(session: FocusSession) = focusDao.upsert(session.toEntity())

    fun observeFocusMinutes(date: Long): Flow<Int> = focusDao.observeFocusMinutes(date)

    fun observeFocusRounds(date: Long): Flow<Int> = focusDao.observeFocusRounds(date)

    fun observeFocusMinutesBetween(from: Long, to: Long): Flow<Int> =
        focusDao.observeFocusMinutesBetween(from, to)

    fun observeDailyFocus(from: Long, to: Long): Flow<List<DailyFocusRow>> =
        focusDao.observeDailyFocus(from, to)

    /** Days that carry at least one focus round; used for the streak calculation. */
    suspend fun focusDates(): List<Long> = focusDao.focusDates()
}
