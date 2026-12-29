package com.timetrace.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.timetrace.core.data.backup.BackupImporter
import com.timetrace.core.data.local.entity.TodoEntity
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.TodoReminderScheduler
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupReminderRestoreTest {

    private class RecordingScheduler : TodoReminderScheduler {
        val cancelled = mutableListOf<String>()
        val scheduled = mutableListOf<Todo>()

        override fun schedule(todo: Todo) {
            scheduled += todo
        }

        override fun cancel(todoId: String) {
            cancelled += todoId
        }
    }

    private fun todo(id: String, reminderAt: Long) = TodoEntity(
        id = id,
        title = id,
        note = "",
        date = 1L,
        isDone = false,
        doneAt = null,
        reminderAt = reminderAt,
        reminderEnabled = true,
        priority = 0,
        sortOrder = 0,
        repeatRule = 0,
        createdAt = 1L,
        updatedAt = 2L,
        isDeleted = false,
        deletedAt = null,
        remoteEtag = null,
        lastSyncedAt = null,
        isDirty = true
    )

    @Test
    fun schedulingFailureReportsACommittedRestoreAndLeavesThePriorSnapshot() = runBlocking {
        val source = TestGraph()
        val destination = TestGraph()
        val scheduler = object : TodoReminderScheduler {
            override fun schedule(todo: Todo) = error("synthetic failure")
            override fun cancel(todoId: String) = Unit
        }
        try {
            source.database.todoDao().upsert(todo("new", reminderAt = 20_000L))
            val oldId = destination.notes.create("before")
            val restore = BackupImporter(destination.database, destination.snapshotDirectory, todoReminders = scheduler)
            val summary = restore.import(source.backup.exportJson("test"))
            assertEquals(true, summary.reminderWarning)
            assertEquals("new", destination.database.todoDao().findById("new")?.title)
            assertEquals(false, restore.interrupted)
            restore.rollback()
            assertEquals("before", destination.notes.getNote(oldId)?.title)
        } finally {
            source.close()
            destination.close()
        }
    }

    @Test
    fun importReplacesRegisteredRemindersOnlyAfterTheRestoreSucceeds() = runBlocking {
        val source = TestGraph()
        val destination = TestGraph()
        val scheduler = RecordingScheduler()
        try {
            source.database.todoDao().upsert(todo("new", reminderAt = 20_000L))
            destination.database.todoDao().upsert(todo("old", reminderAt = 10_000L))
            val json = source.backup.exportJson("test")

            BackupImporter(destination.database, destination.snapshotDirectory, todoReminders = scheduler).import(json)

            assertEquals(listOf("old"), scheduler.cancelled)
            assertEquals(listOf("new"), scheduler.scheduled.map { it.id })
        } finally {
            source.close()
            destination.close()
        }
    }
}
