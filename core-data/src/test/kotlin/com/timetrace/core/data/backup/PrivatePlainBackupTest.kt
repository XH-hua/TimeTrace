package com.timetrace.core.data.backup

import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The plaintext copy is the one document whose *content* must be readable outside the
 * app, so the round trip is worth pinning: an escaping bug here would silently corrupt a
 * private memo on export or import.
 */
class PrivatePlainBackupTest {

    private fun note(
        id: String = "note-1",
        title: String = "标题",
        content: String = "正文",
        color: NoteColor = NoteColor.BLUE,
        folderId: String? = null
    ) = Note(
        id = id,
        title = title,
        content = content,
        createdAt = 1_000L,
        updatedAt = 2_000L,
        isPinned = true,
        isArchived = false,
        color = color,
        folderId = folderId,
        isPrivate = true
    )

    @Test
    fun `round trip keeps every field`() {
        val folder = "folder-1"
        val json = PrivatePlainBackup.encode(
            notes = listOf(note(folderId = folder)),
            folderNames = mapOf(folder to "工作"),
            appVersion = "0.9.3",
            now = 42L
        )
        val decoded = PrivatePlainBackup.decode(json)

        assertEquals(1, decoded.size)
        val copy = decoded.single()
        assertEquals("note-1", copy.id)
        assertEquals("标题", copy.title)
        assertEquals("正文", copy.content)
        assertEquals(1_000L, copy.createdAt)
        assertEquals(2_000L, copy.updatedAt)
        assertTrue(copy.isPinned)
        assertFalse(copy.isArchived)
        assertEquals(NoteColor.BLUE.ordinal, copy.color)
        assertEquals(folder, copy.folderId)
        assertEquals("工作", copy.folderName)
    }

    @Test
    fun `content that needs escaping survives`() {
        val tricky = "引号\" 反斜杠\\ 换行\n制表\t 结束"
        val json = PrivatePlainBackup.encode(
            notes = listOf(note(content = tricky)),
            folderNames = emptyMap(),
            appVersion = "0.9.3"
        )
        assertEquals(tricky, PrivatePlainBackup.decode(json).single().content)
    }

    @Test
    fun `empty export decodes to an empty list`() {
        val json = PrivatePlainBackup.encode(emptyList(), emptyMap(), "0.9.3")
        assertTrue(PrivatePlainBackup.decode(json).isEmpty())
    }

    @Test
    fun `an ordinary backup is not accepted as a private copy`() {
        val thrown = runCatching {
            PrivatePlainBackup.decode("{\"format\":\"timetrace-backup\",\"version\":2}")
        }.exceptionOrNull()
        assertTrue(thrown is JsonParseException)
    }

    @Test
    fun `out of range colour is clamped instead of crashing the importer`() {
        val json = PrivatePlainBackup.encode(
            notes = listOf(note()),
            folderNames = emptyMap(),
            appVersion = "0.9.3"
        ).replace("\"color\": 5", "\"color\": 999")
        assertEquals(NoteColor.entries.lastIndex, PrivatePlainBackup.decode(json).single().color)
    }

    @Test
    fun `a note without a folder reports nulls`() {
        val json = PrivatePlainBackup.encode(
            notes = listOf(note(folderId = null)),
            folderNames = mapOf("unused" to "无关"),
            appVersion = "0.9.3"
        )
        val copy = PrivatePlainBackup.decode(json).single()
        assertNull(copy.folderId)
        assertNull(copy.folderName)
    }
}
