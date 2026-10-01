package com.timetrace.core.data.di

import android.content.Context
import androidx.room.Room
import com.timetrace.core.data.backup.BackupExporter
import com.timetrace.core.data.backup.BackupImporter
import com.timetrace.core.data.local.TimeTraceDatabase
import com.timetrace.core.data.repository.FocusRepository
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.TagRepository
import com.timetrace.core.data.repository.TodoReminderScheduler
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.SettingsRepository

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
            folderDao = database.folderDao()
        )
    }

    /** Restores a file written by [backup]. */
    val restore: BackupImporter by lazy { BackupImporter(database) }

    val notes: NoteRepository by lazy { NoteRepository(database.noteDao(), database.tagDao()) }
    val todos: TodoRepository by lazy {
        TodoRepository(database.todoDao(), reminderScheduler)
    }
    val focus: FocusRepository by lazy { FocusRepository(database.focusDao(), database.todoDao()) }
    val tags: TagRepository by lazy { TagRepository(database.tagDao()) }
    val folders: FolderRepository by lazy {
        FolderRepository(database.folderDao(), database.noteDao())
    }
    val settings: SettingsRepository by lazy { SettingsRepository(appContext) }
}
