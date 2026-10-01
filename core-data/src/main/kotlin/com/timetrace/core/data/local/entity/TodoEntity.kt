package com.timetrace.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.timetrace.core.data.model.Priority
import com.timetrace.core.data.model.RepeatRule
import com.timetrace.core.data.model.Tag
import com.timetrace.core.data.model.Todo

@Entity(
    tableName = "todos",
    indices = [
        Index("date"),
        Index("isDeleted"),
        Index("isDone"),
        Index("reminderAt"),
        Index("updatedAt"),
        Index("isDirty")
    ]
)
data class TodoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val note: String,
    val date: Long,
    val isDone: Boolean,
    val doneAt: Long?,
    val reminderAt: Long?,
    val reminderEnabled: Boolean,
    val priority: Int,
    val sortOrder: Int,
    val repeatRule: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val deletedAt: Long?,
    val remoteEtag: String?,
    val lastSyncedAt: Long?,
    val isDirty: Boolean
)

fun TodoEntity.toDomain(tags: List<Tag> = emptyList()): Todo = Todo(
    id = id,
    title = title,
    note = note,
    date = date,
    isDone = isDone,
    doneAt = doneAt,
    reminderAt = reminderAt,
    reminderEnabled = reminderEnabled,
    priority = Priority.entries.getOrElse(priority) { Priority.NORMAL },
    sortOrder = sortOrder,
    repeat = RepeatRule.entries.getOrElse(repeatRule) { RepeatRule.NONE },
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    deletedAt = deletedAt,
    tags = tags
)

fun Todo.toEntity(): TodoEntity = TodoEntity(
    id = id,
    title = title,
    note = note,
    date = date,
    isDone = isDone,
    doneAt = doneAt,
    reminderAt = reminderAt,
    reminderEnabled = reminderEnabled,
    priority = priority.ordinal,
    sortOrder = sortOrder,
    repeatRule = repeat.ordinal,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    deletedAt = deletedAt,
    remoteEtag = null,
    lastSyncedAt = null,
    isDirty = true
)
