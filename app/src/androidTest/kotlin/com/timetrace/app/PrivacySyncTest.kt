package com.timetrace.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.timetrace.core.data.backup.BackupArchive
import com.timetrace.core.data.backup.BackupExporter
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.security.VaultStatus
import com.timetrace.feature.sync.Resolution
import java.util.Base64
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PrivacySyncTest {
    @Test fun singleUseConversionClosesSessionAndRejectsStalePublicWrites() = runBlocking {
        val graph = TestGraph()
        val vault = graph.vault
        val password = "synthetic-pass"
        try {
            val dao = graph.database.noteDao()
            val privateNotes = PrivateNoteRepository(dao, vault)
            val id = graph.notes.create("synthetic-headline", "synthetic-body")
            val stale = requireNotNull(graph.notes.getNote(id))
            graph.settings.setNoteReadOnly(id, true)
            graph.settings.setReadingPosition(id, "position")
            assertNotNull(vault.setup(password.toCharArray()))
            assertTrue(runCatching { graph.sync.convert(id, privateNotes, "wrong".toCharArray(), null) }.isFailure)
            assertNotNull(graph.notes.getNote(id))
            assertTrue(vault.unlock(password.toCharArray()))
            val chars = password.toCharArray()
            var cleared = false
            assertEquals("已设为私密", graph.sync.convert(id, privateNotes, chars, null) {
                assertTrue(chars.all { it == '\u0000' })
                cleared = true
            })
            assertTrue(cleared)
            assertNull(vault.sessionKey)
            assertEquals(VaultStatus.Locked, vault.state.value.status)
            assertNull(graph.settings.getReadingPosition(id))
            assertFalse(id in graph.settings.settings.first().readOnlyNoteIds)
            assertNull(graph.notes.getNote(id))
            assertNull(privateNotes.getNote(id))
            assertTrue(dao.allPublicWithTags().isEmpty())
            assertTrue(dao.dirtyNotes().isEmpty())
            assertTrue(runCatching { graph.notes.save(stale) }.isFailure)
            graph.notes.moveToTrash(id)
            graph.notes.deleteForever(id)
            val zip = BackupExporter(graph.database, vault).exportZip("test")
            val json = BackupArchive.decode(zip)
            assertFalse(json.contains(stale.title) || json.contains(stale.content))
            assertTrue(vault.unlock(password.toCharArray()))
            assertEquals(stale.content, privateNotes.getNote(id)?.content)
            assertFalse(requireNotNull(dao.findPrivate(id)).note.isDeleted)
            privateNotes.moveToTrash(id)
            assertTrue(privateNotes.observeTrash().first().any { it.id == id })
            privateNotes.restore(id)
            assertTrue(privateNotes.makePublic(id))
            assertEquals(stale.content, graph.notes.getNote(id)?.content)
        } finally {
            vault.lock()
            graph.close()
        }
    }

    @Test fun editedSyncedNoteKeepsOriginButChangedTargetResetsIt() = runBlocking {
        val graph = TestGraph()
        try {
            val url = "https://localhost/"
            val dao = graph.database.noteDao()
            graph.sync.configure(url, "synthetic", "first", "synthetic", reuse = false, save = true)
            val id = graph.notes.create("memo", "before")
            dao.markSynced(id, null, 42)
            graph.notes.save(requireNotNull(graph.notes.getNote(id)).copy(content = "after"))
            assertEquals(42L, dao.findPublicEntity(id)?.lastSyncedAt)
            graph.settings.setLastBackupExportAt(10)
            graph.settings.setLastSyncAt(11)
            graph.settings.setCloudBackupAt(12)
            graph.settings.markConflict("test", true)
            assertTrue(runCatching {
                graph.sync.configure(url, "different", "first", "", reuse = true, save = true)
            }.isFailure)
            assertEquals("synthetic", graph.settings.settings.first().syncAccount)
            graph.sync.configure(url, "synthetic", "first", "", reuse = true, save = true)
            assertEquals(12L, graph.settings.settings.first().cloudBackupAt)
            graph.sync.configure(url, "synthetic", "second", "", reuse = true, save = true)
            val changed = graph.settings.settings.first()
            assertNull(changed.lastBackupExportAt)
            assertNull(changed.lastSyncAt)
            assertNull(changed.cloudBackupAt)
            assertTrue(changed.conflicts.isEmpty())
            assertNull(dao.findPublicEntity(id)?.lastSyncedAt)
            assertTrue(requireNotNull(dao.findPublicEntity(id)).isDirty)
        } finally { graph.close() }
    }

    @Test fun bothSidesSurviveUntilFreshComparisonIsConfirmed() = runBlocking {
        val graph = TestGraph()
        try {
            for (choice in Resolution.entries) {
                val id = graph.notes.create("local", "local-body")
                val copy = graph.notes.create("cloud (冲突副本 2026-01-01 12:10)", "remote-body")
                val token = "notes:" + Base64.getEncoder().encodeToString(id.toByteArray()) + ":" + copy
                graph.settings.markConflict(token, true)
                val stale = requireNotNull(graph.sync.comparison(token))
                graph.notes.rename(id, "changed")
                assertTrue(runCatching { graph.sync.resolve(token, stale, choice) }.isFailure)
                assertTrue(token in graph.settings.settings.first().conflicts)
                val shown = requireNotNull(graph.sync.comparison(token))
                assertTrue(shown.local.contains("local-body") && shown.remote.contains("remote-body"))
                graph.sync.resolve(token, shown, choice)
                assertFalse(token in graph.settings.settings.first().conflicts)
                val result = requireNotNull(graph.notes.getNote(id))
                assertEquals(if (choice == Resolution.CLOUD) "cloud" else "changed", result.title)
                assertEquals(if (choice == Resolution.CLOUD) "remote-body" else "local-body", result.content)
                val other = requireNotNull(graph.database.noteDao().findPublicEntity(copy))
                assertEquals(choice != Resolution.BOTH, other.isDeleted)
                assertEquals(if (choice == Resolution.CLOUD) "local-body" else "remote-body", other.content)
            }
        } finally { graph.close() }
    }
}
