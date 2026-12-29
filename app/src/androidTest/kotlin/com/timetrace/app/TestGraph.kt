package com.timetrace.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.timetrace.core.data.backup.BackupExporter
import com.timetrace.core.data.backup.BackupImporter
import com.timetrace.core.data.local.TimeTraceDatabase
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.TagRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.feature.sync.SyncRepository
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.timetrace.core.data.security.VaultRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking


/**
 * Real repositories over an in-memory database.
 *
 * Deliberately not a pile of mocks. The bugs that actually reached the user — search
 * flashing the whole library, the pomodoro break being unreachable, the swipe background
 * bleeding through — all lived in the wiring between ViewModel, repository and SQL. Mocks
 * would have agreed with whatever the production code believed and reported green.
 */
class TestGraph {

    val context: Context = ApplicationProvider.getApplicationContext()

    val database: TimeTraceDatabase =
        Room.inMemoryDatabaseBuilder(context, TimeTraceDatabase::class.java)
            .allowMainThreadQueries()
            .build()

    val snapshotDirectory = java.nio.file.Files.createTempDirectory(
        context.noBackupFilesDir.toPath(), "synthetic-restore-"
    ).toFile()
    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)
    private fun preferences(name: String) = PreferenceDataStoreFactory.create(scope = scope) {
        snapshotDirectory.resolve("$name.preferences_pb")
    }
    val settings = SettingsRepository(context, preferences("settings"))
    val vault by lazy { VaultRepository(context, 1_000, scope, preferences("vault")) }
    val tags = TagRepository(database.tagDao())
    val notes = NoteRepository(database.noteDao(), database.tagDao())
    val todos = TodoRepository(database.todoDao())
    val backup = BackupExporter(database)
    val folders = FolderRepository(database.folderDao(), database.noteDao())
    val restore = BackupImporter(database, snapshotDirectory)
    val sync = SyncRepository(settings, database)

    fun close() {
        runBlocking { job.cancelAndJoin() }
        database.close()
        snapshotDirectory.deleteRecursively()
    }
}
