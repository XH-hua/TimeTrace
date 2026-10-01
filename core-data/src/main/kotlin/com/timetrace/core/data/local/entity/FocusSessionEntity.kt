package com.timetrace.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.timetrace.core.data.model.FocusKind
import com.timetrace.core.data.model.FocusSession

@Entity(
    tableName = "focus_sessions",
    indices = [
        Index("date"),
        Index("todoId"),
        Index("isDeleted"),
        Index("isDirty")
    ]
)
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val todoId: String?,
    val startAt: Long,
    val endAt: Long?,
    val date: Long,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val completed: Boolean,
    val kind: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val deletedAt: Long?,
    val remoteEtag: String?,
    val lastSyncedAt: Long?,
    val isDirty: Boolean
)

fun FocusSessionEntity.toDomain(todoTitle: String? = null): FocusSession = FocusSession(
    id = id,
    todoId = todoId,
    todoTitle = todoTitle,
    startAt = startAt,
    endAt = endAt,
    date = date,
    plannedMinutes = plannedMinutes,
    actualMinutes = actualMinutes,
    completed = completed,
    kind = FocusKind.entries.getOrElse(kind) { FocusKind.FOCUS },
    isDeleted = isDeleted,
    deletedAt = deletedAt
)

fun FocusSession.toEntity(): FocusSessionEntity = FocusSessionEntity(
    id = id,
    todoId = todoId,
    startAt = startAt,
    endAt = endAt,
    date = date,
    plannedMinutes = plannedMinutes,
    actualMinutes = actualMinutes,
    completed = completed,
    kind = kind.ordinal,
    createdAt = startAt,
    updatedAt = endAt ?: startAt,
    isDeleted = isDeleted,
    deletedAt = deletedAt,
    remoteEtag = null,
    lastSyncedAt = null,
    isDirty = true
)
