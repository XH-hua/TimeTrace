package com.timetrace.core.data.di

import android.content.Context
import androidx.room.Room
import com.timetrace.core.data.backup.BackupExporter
import com.timetrace.core.data.backup.BackupImporter
import com.timetrace.core.data.local.TimeTraceDatabase
import com.timetrace.core.data.repository.FocusRepository
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.repository.TagRepository
import com.timetrace.core.data.repository.TodoReminderScheduler
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.security.VaultRepository
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.sync.SyncStatusRepository

/**
 * Hand-rolled dependency container. The app is small enough that a DI framework would
 * cost more than it saves, and this keeps the module graph explicit.
 */
class AppContainer(
    context: Context,
    private val reminderScheduler: TodoReminderScheduler? = null
) {

    private val appContext = context.applicationContext

    val database: TimeTraceDatabase by lazy {
        Room.databaseBuilder(appContext, TimeTraceDatabase::class.java, TimeTraceDatabase.NAME)
            .addMigrations(*TimeTraceDatabase.MIGRATIONS)
            .build()
    }

    /** Reads every table for 设置 · 导出备份. */
    val backup: BackupExporter by lazy {
        BackupExporter(
            noteDao = database.noteDao(),
            todoDao = database.todoDao(),
            focusDao = database.focusDao(),
            tagDao = database.tagDao(),
            folderDao = database.folderDao(),
            vault = vault
        )
    }

    /** Restores a file written by [backup]. */
    val restore: BackupImporter by lazy {
        BackupImporter(database, vault, reminderScheduler)
    }

    /**
     * 隐私备忘录 key material and lock state. Lives above the repositories because both
     * 隐私 page and the backup importer have to move it around together with the rows.
     */
    val vault: VaultRepository by lazy { VaultRepository(appContext) }

    val notes: NoteRepository by lazy { NoteRepository(database.noteDao(), database.tagDao()) }
    /** The only way to read or write private memos; see [PrivateNoteRepository]. */
    val privateNotes: PrivateNoteRepository by lazy {
        PrivateNoteRepository(database.noteDao(), vault)
    }
    val todos: TodoRepository by lazy {
        TodoRepository(database.todoDao(), reminderScheduler)
    }
    val focus: FocusRepository by lazy { FocusRepository(database.focusDao(), database.todoDao()) }
    val tags: TagRepository by lazy { TagRepository(database.tagDao()) }
    val folders: FolderRepository by lazy {
        FolderRepository(database.folderDao(), database.noteDao())
    }
    val settings: SettingsRepository by lazy { SettingsRepository(appContext) }

    /**
     * Read-only view of the sync backlog, for the memo list's top-chrome sync line. Separate
     * from feature-sync's SyncRepository so feature-note does not have to depend on the
     * WebDAV client.
     */
    val syncStatus: SyncStatusRepository by lazy {
        SyncStatusRepository(
            settings = settings,
            noteDao = database.noteDao(),
            todoDao = database.todoDao(),
            folderDao = database.folderDao(),
            focusDao = database.focusDao()
        )
    }
}
