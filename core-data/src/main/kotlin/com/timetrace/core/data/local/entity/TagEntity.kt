package com.timetrace.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.timetrace.core.data.model.Tag

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true), Index("isDeleted")]
)
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val deletedAt: Long?
)

/** Join table: which tags a note carries. */
@Entity(tableName = "note_tags", primaryKeys = ["noteId", "tagId"], indices = [Index("tagId")])
data class NoteTagCrossRef(
    val noteId: String,
    val tagId: String
)

/** Join table: which tags a todo carries. */
@Entity(tableName = "todo_tags", primaryKeys = ["todoId", "tagId"], indices = [Index("tagId")])
data class TodoTagCrossRef(
    val todoId: String,
    val tagId: String
)

fun TagEntity.toDomain(): Tag = Tag(id = id, name = name, color = color)

fun Tag.toEntity(): TagEntity = TagEntity(
    id = id,
    name = name,
    color = color,
    createdAt = System.currentTimeMillis(),
    updatedAt = System.currentTimeMillis(),
    isDeleted = false,
    deletedAt = null
)
