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

    val settings = SettingsRepository(context)
    val tags = TagRepository(database.tagDao())
    val notes = NoteRepository(database.noteDao(), database.tagDao())
    val todos = TodoRepository(database.todoDao())
    val backup = BackupExporter(
        database.noteDao(),
        database.todoDao(),
        database.focusDao(),
        database.tagDao(),
        database.folderDao()
    )
    val folders = FolderRepository(database.folderDao(), database.noteDao())
    val restore = BackupImporter(database)
    val sync = SyncRepository(settings, database, context)

    fun close() {
        database.close()
    }
}
