package com.timetrace.core.data.backup

import com.timetrace.core.data.local.entity.FolderEntity
import com.timetrace.core.data.local.entity.FocusSessionEntity
import com.timetrace.core.data.local.entity.NoteEntity
import com.timetrace.core.data.local.entity.TagEntity
import com.timetrace.core.data.local.entity.TodoEntity

/**
 * One JSON object per entity, shared by the backup file and the 坚果云 sync files.
 *
 * Kept in one place on purpose: if the backup and the sync grew their own field lists
 * they would drift, and a row that syncs correctly but restores wrong is a nasty bug to
 * find. Anything local-only (remoteEtag, lastSyncedAt, isDirty) is deliberately absent —
 * it describes this device's relationship to the cloud, not the row itself.
 */
object EntityJson {

    // ---- writing -----------------------------------------------------------------

    fun noteToJson(entity: NoteEntity, tagIds: List<String>): String = obj(
        "id" to str(entity.id),
        "title" to str(entity.title),
        "content" to str(entity.content),
        "createdAt" to num(entity.createdAt),
        "updatedAt" to num(entity.updatedAt),
        "isPinned" to bool(entity.isPinned),
        "isArchived" to bool(entity.isArchived),
        "isDeleted" to bool(entity.isDeleted),
        "deletedAt" to nullable(entity.deletedAt),
        "reminderAt" to nullable(entity.reminderAt),
        "color" to num(entity.color),
        "folderId" to nullableString(entity.folderId),
        // Private memos travel as their ciphertext, with the flag that says so. A backup
        // written without it would import the ciphertext as a normal memo: unreadable in
        // the list and impossible to decrypt later.
        "isPrivate" to bool(entity.isPrivate),
        "tagIds" to strArray(tagIds)
    )

    fun todoToJson(entity: TodoEntity, tagIds: List<String>): String = obj(
        "id" to str(entity.id),
        "title" to str(entity.title),
        "note" to str(entity.note),
        "date" to num(entity.date),
        "isDone" to bool(entity.isDone),
        "doneAt" to nullable(entity.doneAt),
        "reminderAt" to nullable(entity.reminderAt),
        "reminderEnabled" to bool(entity.reminderEnabled),
        "priority" to num(entity.priority),
        "sortOrder" to num(entity.sortOrder),
        "repeatRule" to num(entity.repeatRule),
        "createdAt" to num(entity.createdAt),
        "updatedAt" to num(entity.updatedAt),
        "isDeleted" to bool(entity.isDeleted),
        "deletedAt" to nullable(entity.deletedAt),
        "tagIds" to strArray(tagIds)
    )

    fun focusToJson(entity: FocusSessionEntity): String = obj(
        "id" to str(entity.id),
        "todoId" to nullableString(entity.todoId),
        "startAt" to num(entity.startAt),
        "endAt" to nullable(entity.endAt),
        "date" to num(entity.date),
        "plannedMinutes" to num(entity.plannedMinutes),
        "actualMinutes" to num(entity.actualMinutes),
        "completed" to bool(entity.completed),
        "kind" to num(entity.kind),
        "createdAt" to num(entity.createdAt),
        "updatedAt" to num(entity.updatedAt),
        "isDeleted" to bool(entity.isDeleted),
        "deletedAt" to nullable(entity.deletedAt)
    )

    fun folderToJson(entity: FolderEntity): String = obj(
        "id" to str(entity.id),
        "name" to str(entity.name),
        "sortOrder" to num(entity.sortOrder),
        "createdAt" to num(entity.createdAt),
        "updatedAt" to num(entity.updatedAt),
        "isDeleted" to bool(entity.isDeleted),
        "deletedAt" to nullable(entity.deletedAt)
    )

    fun tagToJson(entity: TagEntity): String = obj(
        "id" to str(entity.id),
        "name" to str(entity.name),
        "color" to num(entity.color),
        "createdAt" to num(entity.createdAt),
        "updatedAt" to num(entity.updatedAt),
        "isDeleted" to bool(entity.isDeleted),
        "deletedAt" to nullable(entity.deletedAt)
    )

    // ---- reading -----------------------------------------------------------------

    fun parseNote(json: String): Pair<NoteEntity, List<String>> =
        noteFromObj(json.asObject("备忘"))

    fun parseTodo(json: String): Pair<TodoEntity, List<String>> =
        todoFromObj(json.asObject("待办"))

    fun parseFocus(json: String): FocusSessionEntity = focusFromObj(json.asObject("专注记录"))

    fun parseTag(json: String): TagEntity = tagFromObj(json.asObject("标签"))

    fun parseFolder(json: String): FolderEntity = folderFromObj(json.asObject("文件夹"))

    fun noteFromObj(o: JsonValue.Obj): Pair<NoteEntity, List<String>> {
        val entity = NoteEntity(
            id = o.str("id") ?: throw JsonParseException("备忘缺少 id"),
            title = o.str("title").orEmpty(),
            content = o.str("content").orEmpty(),
            createdAt = o.long("createdAt") ?: 0L,
            updatedAt = o.long("updatedAt") ?: 0L,
            isPinned = o.bool("isPinned") ?: false,
            isArchived = o.bool("isArchived") ?: false,
            isDeleted = o.bool("isDeleted") ?: false,
            deletedAt = o.long("deletedAt"),
            reminderAt = o.long("reminderAt"),
            color = o.int("color") ?: 0,
            folderId = o.str("folderId"),
            isPrivate = o.bool("isPrivate") ?: false,
            remoteEtag = null,
            lastSyncedAt = null,
            isDirty = true
        )
        return entity to o.tagIds()
    }

    fun todoFromObj(o: JsonValue.Obj): Pair<TodoEntity, List<String>> {
        val entity = TodoEntity(
            id = o.str("id") ?: throw JsonParseException("待办缺少 id"),
            title = o.str("title").orEmpty(),
            note = o.str("note").orEmpty(),
            date = o.long("date") ?: 0L,
            isDone = o.bool("isDone") ?: false,
            doneAt = o.long("doneAt"),
            reminderAt = o.long("reminderAt"),
            reminderEnabled = o.bool("reminderEnabled") ?: false,
            priority = o.int("priority") ?: 0,
            sortOrder = o.int("sortOrder") ?: 0,
            repeatRule = o.int("repeatRule") ?: 0,
            createdAt = o.long("createdAt") ?: 0L,
            updatedAt = o.long("updatedAt") ?: 0L,
            isDeleted = o.bool("isDeleted") ?: false,
            deletedAt = o.long("deletedAt"),
            remoteEtag = null,
            lastSyncedAt = null,
            isDirty = true
        )
        return entity to o.tagIds()
    }

    fun focusFromObj(o: JsonValue.Obj): FocusSessionEntity {
        val startAt = o.long("startAt") ?: 0L
        val endAt = o.long("endAt")
        return FocusSessionEntity(
            id = o.str("id") ?: throw JsonParseException("专注记录缺少 id"),
            todoId = o.str("todoId"),
            startAt = startAt,
            endAt = endAt,
            date = o.long("date") ?: 0L,
            plannedMinutes = o.int("plannedMinutes") ?: 0,
            actualMinutes = o.int("actualMinutes") ?: 0,
            completed = o.bool("completed") ?: false,
            kind = o.int("kind") ?: 0,
            // Older files predate these two; fall back to the timestamps they imply.
            createdAt = o.long("createdAt") ?: startAt,
            updatedAt = o.long("updatedAt") ?: (endAt ?: startAt),
            isDeleted = o.bool("isDeleted") ?: false,
            deletedAt = o.long("deletedAt"),
            remoteEtag = null,
            lastSyncedAt = null,
            isDirty = true
        )
    }

    fun folderFromObj(o: JsonValue.Obj): FolderEntity = FolderEntity(
        id = o.str("id") ?: throw JsonParseException("文件夹缺少 id"),
        name = o.str("name").orEmpty(),
        sortOrder = o.int("sortOrder") ?: 0,
        createdAt = o.long("createdAt") ?: 0L,
        updatedAt = o.long("updatedAt") ?: 0L,
        isDeleted = o.bool("isDeleted") ?: false,
        deletedAt = o.long("deletedAt"),
        remoteEtag = null,
        lastSyncedAt = null,
        isDirty = true
    )

    fun tagFromObj(o: JsonValue.Obj): TagEntity = TagEntity(
        id = o.str("id") ?: throw JsonParseException("标签缺少 id"),
        name = o.str("name").orEmpty(),
        color = o.int("color") ?: 0,
        createdAt = o.long("createdAt") ?: 0L,
        updatedAt = o.long("updatedAt") ?: 0L,
        isDeleted = o.bool("isDeleted") ?: false,
        deletedAt = o.long("deletedAt")
    )

    // ---- plumbing ----------------------------------------------------------------

    private fun JsonValue.Obj.tagIds(): List<String> =
        arr("tagIds").mapNotNull { (it as? JsonValue.Str)?.value }

    private fun String.asObject(what: String): JsonValue.Obj =
        JsonReader.parse(this).objOrNull() ?: throw JsonParseException(what + " JSON 不是一个对象")

    private fun obj(vararg fields: Pair<String, String>): String =
        fields.joinToString(", ", "{", "}") { (key, value) -> jsonString(key) + ": " + value }

    private fun str(value: String): String = jsonString(value)
    private fun num(value: Long): String = value.toString()
    private fun num(value: Int): String = value.toString()
    private fun bool(value: Boolean): String = value.toString()
    private fun nullable(value: Long?): String = value?.toString() ?: "null"
    private fun nullableString(value: String?): String =
        if (value == null) "null" else jsonString(value)

    private fun strArray(values: List<String>): String =
        values.joinToString(", ", "[", "]") { jsonString(it) }
}
