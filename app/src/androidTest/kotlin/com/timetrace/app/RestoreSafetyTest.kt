package com.timetrace.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.timetrace.core.data.backup.BackupArchive
import com.timetrace.core.data.backup.BackupExporter
import com.timetrace.core.data.backup.BackupImporter
import com.timetrace.core.data.local.entity.toEntity
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.security.BackupVault
import com.timetrace.core.data.security.VaultCrypto
import com.timetrace.core.data.security.VaultMeta
import com.timetrace.core.data.security.VaultRepository
import java.io.File
import java.io.IOException
import java.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** In-memory Room, disposable no-backup directory and synthetic wrappings, never the device vault. */
@RunWith(AndroidJUnit4::class)
class RestoreSafetyTest {
    private class MemoryVault(var value: VaultMeta? = null) : BackupVault {
        var failOnce: Throwable? = null
        override suspend fun exportMeta() = value
        override suspend fun replaceFromBackup(meta: VaultMeta?) {
            value = meta
            failOnce?.let { failOnce = null; throw it }
        }
    }

    private val secret = "synthetic-password"
    private val recovery = VaultCrypto.generateRecoveryCode()

    private suspend fun privateArchive(graph: TestGraph): ByteArray {
        val key = VaultCrypto.randomBytes(32)
        val salt1 = VaultCrypto.randomBytes(16)
        val salt2 = VaultCrypto.randomBytes(16)
        fun wrap(text: String, salt: ByteArray, aad: String) = VaultCrypto.seal(
            VaultCrypto.deriveKek(text.toCharArray(), salt, 1000), key, aad.toByteArray())
        val meta = VaultMeta(
            1000, Base64.getEncoder().encodeToString(salt1), wrap(secret, salt1, VaultRepository.AAD_VAULT),
            1000, Base64.getEncoder().encodeToString(salt2),
            wrap(VaultCrypto.normalizeRecoveryCode(recovery), salt2, VaultRepository.AAD_RECOVERY)
        )
        val id = "synthetic-private"
        val row = Note(
            id, createdAt = 1, updatedAt = 2, isPrivate = true,
            title = VaultCrypto.sealText(key, "private-title", id.toByteArray()),
            content = VaultCrypto.sealText(key, "private-content", id.toByteArray())
        )
        graph.database.noteDao().upsert(row.toEntity())
        VaultCrypto.wipe(key)
        check(runCatching { graph.backup.exportZip("test") }.isFailure)
        return BackupExporter(graph.database, MemoryVault(meta)).exportZip("test")
    }

    @Test fun verifyBeforeSnapshotAndRestoreEitherWay() = runBlocking {
        val source = TestGraph()
        val dest = TestGraph()
        try {
            val bytes = privateArchive(source)
            val json = BackupArchive.decode(bytes)
            assertFalse(json.contains("private-title") || json.contains("private-content"))
            assertFalse(json.contains(secret) || json.contains(recovery))
            val oldId = dest.notes.create("ordinary", "synthetic")
            val vault = MemoryVault()
            val restore = BackupImporter(dest.database, dest.snapshotDirectory, vault)
            assertEquals(1, restore.preview(bytes).privateNotes)
            assertTrue(runCatching { restore.restore(bytes, "wrong") }.isFailure)
            assertTrue(runCatching { restore.restore(json.replace("synthetic-private", "different-id").toByteArray(), secret) }.isFailure)
            assertTrue(runCatching { restore.preview(json.replace("wrappedKey", "wrongField").toByteArray()) }.isFailure)
            assertNotNull(dest.notes.getNote(oldId))
            assertEquals(0L, restore.snapshotSize)
            assertNull(vault.value)
            restore.restore(bytes, secret)
            assertNotNull(vault.value)
            assertNull(dest.notes.getNote(oldId))
            assertTrue(dest.database.noteDao().allPublicWithTags().isEmpty())
            assertTrue(restore.snapshotSize > 0)
            assertFalse(restore.interrupted)
            restore.rollback()
            assertNull(vault.value)
            assertNotNull(dest.notes.getNote(oldId))
            assertEquals(1, dest.snapshotDirectory.listFiles()!!.size)
            restore.restore(json.toByteArray(), recovery.lowercase())
            assertNotNull(vault.value)
            assertEquals(1, dest.snapshotDirectory.listFiles()!!.size)
            restore.clearSnapshot()
            assertEquals(0L, restore.snapshotSize)
        } finally {
            dest.close()
            source.close()
        }
    }

    @Test fun dataStoreFailureAndCancellationRestoreBothStores() = runBlocking {
        val source = TestGraph()
        val dest = TestGraph()
        try {
            val bytes = privateArchive(source)
            val oldId = dest.notes.create("original")
            dest.database.noteDao().markSynced(oldId, null, 42)
            val vault = MemoryVault()
            val restore = BackupImporter(dest.database, dest.snapshotDirectory, vault)
            for (failure in listOf(IOException("synthetic failure"), CancellationException("cancelled"))) {
                vault.failOnce = failure
                assertTrue(runCatching { restore.restore(bytes, secret) }.isFailure)
                assertEquals(42L, dest.database.noteDao().findPublic(oldId)?.note?.lastSyncedAt)
                assertNull(vault.value)
                assertFalse(restore.interrupted)
            }
        } finally {
            source.close()
            dest.close()
        }
    }

    @Test fun startupRecoversLastSnapshotOnlyWhenPending() = runBlocking {
        val graph = TestGraph()
        try {
            val old = privateArchive(graph)
            graph.database.noteDao().deleteAll()
            graph.notes.create("interrupted replacement")
            val vault = MemoryVault()
            val dir = graph.snapshotDirectory
            File(dir, "before-restore.zip").writeBytes(old)
            File(dir, "restore.pending").writeBytes(byteArrayOf(1))
            val importer = BackupImporter(graph.database, dir, vault)
            importer.recoverInterrupted()
            assertTrue(graph.database.noteDao().allPublicWithTags().isEmpty())
            assertNotNull(vault.value)
            assertFalse(importer.interrupted)
            val after = graph.notes.create("after recovery")
            File(dir, "before-restore.tmp").writeBytes(old)
            assertTrue(importer.needsRecovery)
            importer.recoverInterrupted()
            assertFalse(importer.needsRecovery)
            assertNotNull(graph.notes.getNote(after))
        } finally {
            graph.close()
        }
    }
}
