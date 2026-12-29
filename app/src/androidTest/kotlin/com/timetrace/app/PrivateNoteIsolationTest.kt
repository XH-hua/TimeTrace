package com.timetrace.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.timetrace.core.data.local.entity.NoteEntity
import com.timetrace.core.data.model.NoteSort
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 隐私备忘录 的隔离面：一行的 `isPrivate` 一旦为 1，所有公开路径都必须看不见它。
 *
 * This is the half of the feature that does not need a passphrase, and it is the half that
 * would leak silently: a single missing `AND isPrivate = 0` shows a ciphertext memo in the
 * list, in search results, or — worse — uploads it on the next sync. The vault itself is
 * covered by VaultCryptoTest (JVM); the pages are covered by manual device runs.
 */
@RunWith(AndroidJUnit4::class)
class PrivateNoteIsolationTest {

    private fun note(id: String, private: Boolean) = NoteEntity(
        id = id,
        title = if (private) "v1:ciphertext" else "公开标题",
        content = if (private) "v1:ciphertext" else "公开正文",
        createdAt = 1L,
        updatedAt = 2L,
        isPinned = false,
        isArchived = false,
        isDeleted = false,
        deletedAt = null,
        reminderAt = null,
        color = 0,
        folderId = null,
        isPrivate = private,
        remoteEtag = null,
        lastSyncedAt = null,
        isDirty = true
    )

    @Test
    fun everyPublicPathExcludesPrivateRows() = runBlocking {
        val graph = TestGraph()
        graph.database.noteDao().upsert(note("p1", private = true))
        graph.database.noteDao().upsert(note("n1", private = false))

        assertTrue(
            "the list must not show a private memo",
            graph.notes.observeNotes(NoteSort.UPDATED_DESC).first().none { it.isPrivate }
        )
        assertEquals(1, graph.notes.observeNotes(NoteSort.UPDATED_DESC).first().size)
        assertTrue(
            "search must not reach into private memos",
            graph.notes.search("ciphertext").first().isEmpty()
        )
        assertTrue(
            "the public recycle bin must not list them",
            graph.notes.observeTrash().first().isEmpty()
        )

        // The sync path is the dangerous one: a private row uploaded once is ciphertext in
        // the cloud forever, and the flag would still say it is private on the other device.
        val dirty = graph.database.noteDao().dirtyNotes()
        assertTrue("a private row must never be queued for sync", dirty.none { it.isPrivate })
        assertTrue("but the public row still is", dirty.any { !it.isPrivate })

        graph.close()
    }

    /**
     * A deleted private memo stays in the private recycle bin only; the public one counts
     * zero, so a locked device cannot even tell that something was deleted.
     */
    @Test
    fun deletedPrivateRowsStayOutOfThePublicTrash() = runBlocking {
        val graph = TestGraph()
        graph.database.noteDao().upsert(note("p1", private = true))
        graph.database.noteDao().softDelete("p1", now = 2L)
        assertTrue("public actions must leave private notes untouched",
            graph.database.noteDao().observePrivateTrash().first().isEmpty())
        graph.database.noteDao().softDeletePrivate("p1", now = 3L)
        graph.notes.emptyTrash()

        assertTrue(graph.notes.observeTrash().first().isEmpty())
        assertEquals(0, graph.notes.observeTrashCount().first())
        assertFalse(
            "it is still there for the private bin",
            graph.database.noteDao().observePrivateTrash().first().isEmpty()
        )

        graph.close()
    }
}
