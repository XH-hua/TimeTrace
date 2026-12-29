package com.timetrace.feature.sync

import com.timetrace.core.data.local.TimeTraceDatabase
import com.timetrace.core.data.local.entity.NoteTagCrossRef
import com.timetrace.core.data.local.entity.TodoTagCrossRef
import com.timetrace.core.data.util.TimeUtils
import java.util.Base64

enum class Resolution(val label: String) { LOCAL("保留本机"), CLOUD("保留云端"), BOTH("两份都保留") }
data class Comparison(val local: String, val remote: String, val revisions: Pair<Long, Long>)

internal fun conflictToken(kind: String, id: String, copy: String) =
    listOf(kind, Base64.getEncoder().encodeToString(id.toByteArray()), copy).joinToString(":")

internal fun parseConflict(token: String): Triple<String, String, String> {
    val (kind, encoded, copy) = token.split(":")
    return Triple(kind, Base64.getDecoder().decode(encoded).decodeToString(), copy)
}

internal suspend fun TimeTraceDatabase.compareConflict(token: String): Comparison? {
    val (kind, id, copy) = parseConflict(token)
    suspend fun read(key: String): Pair<String, Long>? {
        fun status(deleted: Boolean) = if (deleted) "（已删除）" else ""
        fun heading(title: String) = if (key == copy) title.originalTitle() else title
        return when (kind) {
            "notes" -> noteDao().findPublicEntity(key)?.run {
                "${heading(title)}${status(isDeleted)}\n$content" to updatedAt
            }
            "todos" -> todoDao().findById(key)?.run {
                val state = if (isDone) "已完成" else "未完成"
                val summary = "${TimeUtils.formatDate(date)} · $state · 优先级 $priority"
                "${heading(title)}${status(isDeleted)}\n$note\n$summary" to updatedAt
            }
            "folders" -> folderDao().findById(key)?.run {
                "${heading(name)}${status(isDeleted)}\n排序 $sortOrder" to updatedAt
            }
            "focus" -> focusDao().all().find { it.id == key }?.run {
                val state = if (completed) "已完成" else "提前结束"
                "${TimeUtils.formatDateTime(startAt)} · $actualMinutes 分钟 · $state${status(isDeleted)}" to updatedAt
            }
            else -> null
        }
    }
    val a = read(id) ?: return null
    val b = read(copy) ?: return null
    return Comparison(a.first, b.first, a.second to b.second)
}

private fun String.originalTitle() = replace(Regex(""" \(冲突副本 \d{4}-\d\d-\d\d \d\d:\d\d\)$"""), "")

internal suspend fun TimeTraceDatabase.resolveConflict(token: String, choice: Resolution) {
    val (kind, id, copy) = parseConflict(token)
    val now = System.currentTimeMillis()
    val cloud = choice == Resolution.CLOUD
    // The surviving version owns the stable id. Retain the other version in the recycle
    // bin, including its own tags, even when the user chose the remote version.
    when (kind) {
        "notes" -> {
            if (cloud) {
                val remote = requireNotNull(noteDao().findPublic(copy))
                val local = requireNotNull(noteDao().findPublic(id))
                noteDao().upsert(remote.note.copy(
                    id = id, title = remote.note.title.originalTitle(), createdAt = local.note.createdAt,
                    updatedAt = now, lastSyncedAt = local.note.lastSyncedAt, isDirty = true
                ))
                noteDao().upsert(local.note.copy(
                    id = copy, updatedAt = now, lastSyncedAt = remote.note.lastSyncedAt,
                    isDeleted = true, deletedAt = now, isDirty = true
                ))
                tagDao().clearNoteTags(id)
                tagDao().clearNoteTags(copy)
                remote.tags.forEach { tagDao().linkNoteTag(NoteTagCrossRef(id, it.id)) }
                local.tags.forEach { tagDao().linkNoteTag(NoteTagCrossRef(copy, it.id)) }
            } else noteDao().softDelete(copy, now)
        }
        "todos" -> {
            if (cloud) {
                val versions = todoDao().allWithTags().associateBy { it.todo.id }
                val remote = versions.getValue(copy)
                val local = versions.getValue(id)
                todoDao().upsert(remote.todo.copy(
                    id = id, title = remote.todo.title.originalTitle(), createdAt = local.todo.createdAt,
                    updatedAt = now, lastSyncedAt = local.todo.lastSyncedAt, isDirty = true
                ))
                todoDao().upsert(local.todo.copy(
                    id = copy, updatedAt = now, lastSyncedAt = remote.todo.lastSyncedAt,
                    isDeleted = true, deletedAt = now, isDirty = true
                ))
                tagDao().clearTodoTags(id)
                tagDao().clearTodoTags(copy)
                remote.tags.forEach { tagDao().linkTodoTag(TodoTagCrossRef(id, it.id)) }
                local.tags.forEach { tagDao().linkTodoTag(TodoTagCrossRef(copy, it.id)) }
            } else todoDao().softDelete(copy, now)
        }
        "folders" -> {
            if (cloud) {
                val remote = requireNotNull(folderDao().findById(copy))
                val local = requireNotNull(folderDao().findById(id))
                folderDao().upsert(remote.copy(
                    id = id, name = remote.name.originalTitle(), createdAt = local.createdAt,
                    updatedAt = now, lastSyncedAt = local.lastSyncedAt, isDirty = true
                ))
                if (remote.isDeleted) noteDao().unfileFolder(id, now)
            }
            noteDao().unfileFolder(copy, now)
            folderDao().softDelete(copy, now)
        }
        "focus" -> {
            val rows = focusDao().all()
            val other = rows.first { it.id == copy }
            val local = rows.first { it.id == id }
            if (cloud) focusDao().upsert(other.copy(
                id = id, createdAt = local.createdAt, updatedAt = now,
                lastSyncedAt = local.lastSyncedAt, isDirty = true
            ))
            val discarded = if (cloud) local else other
            focusDao().upsert(discarded.copy(
                id = copy, isDeleted = true, deletedAt = now, updatedAt = now,
                lastSyncedAt = other.lastSyncedAt, isDirty = true
            ))
        }
    }
}
