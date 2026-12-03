package com.timetrace.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.data.model.Tag

/**
 * Room row for a memo. UUID primary keys keep identity stable across devices and
 * WebDAV sync; [remoteEtag] is the坚果云 validator of the last uploaded revision and
 * [isDirty] marks a row that still has to be pushed.
 */
@Entity(
    tableName = "notes",
    indices = [
        Index("isDeleted"),
        Index("isArchived"),
        Index("isPinned"),
        Index("updatedAt"),
        Index("isDirty"),
        Index("folderId"),
        Index("isPrivate")
    ]
)
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val isDeleted: Boolean,
    val deletedAt: Long?,
    val reminderAt: Long?,
    val color: Int,
    /** null means 未分类; a folder never nests. */
    val folderId: String?,
    /**
     * 1 = 隐私备忘录. [title] and [content] then hold `v1:…` AES-GCM ciphertext produced by
     * VaultCrypto with the note id as AAD; every public query filters these rows out, and
     * only PrivateNoteRepository reads or writes them.
     */
    val isPrivate: Boolean,
    val remoteEtag: String?,
    val lastSyncedAt: Long?,
    val isDirty: Boolean
)

fun NoteEntity.toDomain(tags: List<Tag> = emptyList()): Note = Note(
    id = id,
    title = title,
    content = content,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPinned = isPinned,
    isArchived = isArchived,
    isDeleted = isDeleted,
    deletedAt = deletedAt,
    reminderAt = reminderAt,
    color = NoteColor.entries.getOrElse(color) { NoteColor.NONE },
    folderId = folderId,
    isPrivate = isPrivate,
    tags = tags
)

fun Note.toEntity(): NoteEntity = NoteEntity(
    id = id,
    title = title,
    content = content,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPinned = isPinned,
    isArchived = isArchived,
    isDeleted = isDeleted,
    deletedAt = deletedAt,
    reminderAt = reminderAt,
    color = color.ordinal,
    folderId = folderId,
    isPrivate = isPrivate,
    remoteEtag = null,
    lastSyncedAt = null,
    isDirty = true
)
