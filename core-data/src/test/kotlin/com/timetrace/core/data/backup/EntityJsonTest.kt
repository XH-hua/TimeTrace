package com.timetrace.core.data.backup

import com.timetrace.core.data.local.entity.NoteEntity
import com.timetrace.core.data.local.entity.TagEntity
import com.timetrace.core.data.local.entity.TodoEntity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A row has to survive a trip through JSON unchanged, because the 坚果云 sync round-trips
 * rows through exactly this codec.
 */
class EntityJsonTest {

    @Test
    fun noteRoundTripsIncludingAwkwardText() {
        val original = NoteEntity(
            id = "n1",
            title = "会议 \"记录\"",
            content = "第一行\n第二行\ttab\\slash",
            createdAt = 1000L,
            updatedAt = 2000L,
            isPinned = true,
            isArchived = false,
            isDeleted = true,
            deletedAt = 3000L,
            reminderAt = null,
            color = 3,
            folderId = "f1",
            isPrivate = false,
            remoteEtag = "ignored",
            lastSyncedAt = 42L,
            isDirty = false
        )
        val (decoded, tagIds) = EntityJson.parseNote(EntityJson.noteToJson(original, listOf("t1", "t2")))

        assertEquals(original.id, decoded.id)
        assertEquals(original.title, decoded.title)
        assertEquals(original.content, decoded.content)
        assertEquals(original.createdAt, decoded.createdAt)
        assertEquals(original.updatedAt, decoded.updatedAt)
        assertEquals(original.isPinned, decoded.isPinned)
        assertEquals(original.isDeleted, decoded.isDeleted)
        assertEquals(original.deletedAt, decoded.deletedAt)
        assertEquals(original.color, decoded.color)
        assertEquals("f1", decoded.folderId)
        assertEquals(listOf("t1", "t2"), tagIds)
        // Local-only sync bookkeeping must not travel.
        assertEquals(null, decoded.remoteEtag)
        assertEquals(null, decoded.lastSyncedAt)
        assertEquals(true, decoded.isDirty)
    }

    /**
     * A private memo's flag has to survive the trip, or a restore turns ciphertext into a
     * normal memo that the list shows as garbage and that can never be decrypted again.
     */
    @Test
    fun privateFlagRoundTrips() {
        val original = NoteEntity(
            id = "p1",
            title = "v1:aaa",
            content = "v1:bbb",
            createdAt = 1L,
            updatedAt = 2L,
            isPinned = false,
            isArchived = false,
            isDeleted = false,
            deletedAt = null,
            reminderAt = null,
            color = 0,
            folderId = null,
            isPrivate = true,
            remoteEtag = null,
            lastSyncedAt = null,
            isDirty = true
        )
        val (decoded, _) = EntityJson.parseNote(EntityJson.noteToJson(original, emptyList()))

        assertEquals(true, decoded.isPrivate)
        assertEquals("v1:aaa", decoded.title)
    }

    @Test
    fun todoRoundTrips() {        val original = TodoEntity(
            id = "t1",
            title = "买菜",
            note = "西红柿",
            date = 86400000L,
            isDone = true,
            doneAt = 90000000L,
            reminderAt = 88000000L,
            reminderEnabled = true,
            priority = 2,
            sortOrder = 5,
            repeatRule = 1,
            createdAt = 1L,
            updatedAt = 2L,
            isDeleted = false,
            deletedAt = null,
            remoteEtag = null,
            lastSyncedAt = null,
            isDirty = true
        )
        val (decoded, tagIds) = EntityJson.parseTodo(EntityJson.todoToJson(original, listOf("work")))

        assertEquals(original.title, decoded.title)
        assertEquals(original.note, decoded.note)
        assertEquals(original.date, decoded.date)
        assertEquals(original.isDone, decoded.isDone)
        assertEquals(original.doneAt, decoded.doneAt)
        assertEquals(original.reminderAt, decoded.reminderAt)
        assertEquals(original.priority, decoded.priority)
        assertEquals(original.repeatRule, decoded.repeatRule)
        assertEquals(listOf("work"), tagIds)
    }

    @Test
    fun tagRoundTrips() {
        val original = TagEntity(
            id = "g1", name = "工作", color = 1,
            createdAt = 5L, updatedAt = 6L, isDeleted = false, deletedAt = null
        )
        val decoded = EntityJson.parseTag(EntityJson.tagToJson(original))
        assertEquals(original, decoded)
    }

    @Test
    fun rejectsAMissingId() {
        val failed = try {
            EntityJson.parseNote("""{"title": "no id"}"""); false
        } catch (expected: JsonParseException) {
            true
        }
        assertEquals(true, failed)
    }
}
