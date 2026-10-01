package com.timetrace.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.timetrace.core.data.model.Folder

/**
 * Room row for a folder.
 *
 * Unlike tags, this table carries the full sync bookkeeping from the start, so folders go
 * through the same three-way merge as notes and todos instead of needing a last-write-wins
 * special case.
 */
@Entity(
    tableName = "folders",
    indices = [Index("isDeleted"), Index("isDirty")]
)
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean,
    val deletedAt: Long?,
    val remoteEtag: String?,
    val lastSyncedAt: Long?,
    val isDirty: Boolean
)

fun FolderEntity.toDomain(): Folder = Folder(
    id = id,
    name = name,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    deletedAt = deletedAt
)

fun Folder.toEntity(): FolderEntity = FolderEntity(
    id = id,
    name = name,
    sortOrder = sortOrder,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isDeleted = isDeleted,
    deletedAt = deletedAt,
    remoteEtag = null,
    lastSyncedAt = null,
    isDirty = true
)
