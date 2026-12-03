package com.timetrace.core.data.repository

import com.timetrace.core.data.local.dao.DailyTodoStatRow
import com.timetrace.core.data.local.dao.TodoDao
import com.timetrace.core.data.local.entity.toDomain
import com.timetrace.core.data.local.entity.toEntity
import com.timetrace.core.data.local.relation.TodoWithTags
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.Priority
import com.timetrace.core.data.model.RepeatRule
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.util.Ids
import com.timetrace.core.data.util.PinyinIndex
import com.timetrace.core.data.util.SearchTerms
import com.timetrace.core.data.util.TimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Same cap the SQL search applies; the in-memory path must not return more. */
private const val SEARCH_LIMIT = 200

/**
 * Single source of truth for todos, reminders and the note → todo hand-off.
 *
 * Every method that changes a todo's reminder state also pushes the change to
 * [reminders], so a stored reminder and a registered alarm can never drift apart.
 */
class TodoRepository(
    private val todoDao: TodoDao,
    private val reminders: TodoReminderScheduler? = null
) {

    private fun TodoWithTags.asDomain(): Todo = todo.toDomain(tags.map { it.toDomain() })

    fun observeByDate(date: Long): Flow<List<Todo>> =
        todoDao.observeByDate(date).map { rows -> rows.map { it.asDomain() } }

    fun observeRange(from: Long, to: Long): Flow<List<Todo>> =
        todoDao.observeRange(from, to).map { rows -> rows.map { it.asDomain() } }

    fun observeTodo(id: String): Flow<Todo?> =
        todoDao.observeById(id).map { it?.asDomain() }

    fun observeTrash(): Flow<List<Todo>> =
        todoDao.observeTrash().map { rows -> rows.map { it.asDomain() } }

    fun observeCountByDate(date: Long): Flow<Int> = todoDao.observeCountByDate(date)
    fun observeDoneCountByDate(date: Long): Flow<Int> = todoDao.observeDoneCountByDate(date)
    fun observeDoneCountBetween(from: Long, to: Long): Flow<Int> =
        todoDao.observeDoneCountBetween(from, to)

    /** Per-day totals and completion counts, for the heat map. */
    fun observeDailyTodoStats(from: Long, to: Long): Flow<List<DailyTodoStatRow>> =
        todoDao.observeDailyTodoStats(from, to)

    suspend fun getTodo(id: String): Todo? = todoDao.findById(id)?.toDomain()

    suspend fun pendingTodos(): List<Todo> = todoDao.pendingTodos().map { it.toDomain() }

    suspend fun pendingReminders(): List<Todo> = todoDao.pendingReminders().map { it.toDomain() }

    suspend fun completedDates(): List<Long> = todoDao.completedDates()

    /**
     * Multi-word search over the title and the note, optionally restricted to one [tag].
     * See NoteRepository.search for why a blank query returns nothing and why a query with
     * ASCII letters is matched in memory (pinyin) instead of by SQL.
     */
    fun search(query: String, tag: String? = null): Flow<List<Todo>> {
        val words = SearchTerms.words(query)
        if (words.isEmpty()) return flowOf(emptyList())
        if (!SearchTerms.hasLetters(query)) {
            val slots = SearchTerms.slots(query)
            return todoDao.search(slots[0], slots[1], slots[2], slots[3], tag.orEmpty())
                .map { rows -> rows.map { it.asDomain() } }
        }
        return todoDao.observeSearchable().map { rows ->
            rows.asSequence()
                .map { it.asDomain() }
                .filter { todo ->
                    (tag.isNullOrEmpty() || todo.tags.any { it.name == tag }) &&
                        matchesPinyinAware(todo, words)
                }
                .take(SEARCH_LIMIT)
                .toList()
        }
    }

    private fun matchesPinyinAware(todo: Todo, words: List<String>): Boolean {
        var pinyin: PinyinIndex.Entry? = null
        return words.all { word ->
            if (todo.title.contains(word, ignoreCase = true) ||
                todo.note.contains(word, ignoreCase = true)
            ) {
                true
            } else {
                val entry = pinyin ?: PinyinIndex.of(
                    todo.id, todo.updatedAt, todo.title, todo.note
                ).also { pinyin = it }
                entry.matches(word.lowercase())
            }
        }
    }

    suspend fun create(
        title: String,
        date: Long,
        note: String = "",
        priority: Priority = Priority.NORMAL,
        reminderAt: Long? = null,
        repeat: RepeatRule = RepeatRule.NONE
    ): String {
        val now = System.currentTimeMillis()
        val todo = Todo(
            id = Ids.newId(),
            title = title,
            note = note,
            date = TimeUtils.startOfDay(date),
            priority = priority,
            reminderAt = reminderAt,
            reminderEnabled = reminderAt != null,
            repeat = repeat,
            createdAt = now,
            updatedAt = now
        )
        todoDao.upsert(todo.toEntity())
        syncAlarm(todo)
        return todo.id
    }

    /** 备忘录 → 待办：carries the title and the body over as the task note. */
    suspend fun createFromNote(note: Note, date: Long = TimeUtils.today()): String =
        create(title = note.displayTitle, date = date, note = note.content)

    suspend fun save(todo: Todo) {
        val updated = todo.copy(updatedAt = System.currentTimeMillis())
        todoDao.upsert(updated.toEntity())
        syncAlarm(updated)
    }

    /**
     * Completing a repeating todo rolls it forward to the next occurrence instead of
     * leaving a finished task behind, which is what 重复待办 in the design doc asks for.
     */
    suspend fun setDone(id: String, done: Boolean) {
        val now = System.currentTimeMillis()
        todoDao.setDone(id, done, if (done) now else null, now)
        val todo = todoDao.findById(id)?.toDomain() ?: return
        syncAlarm(todo)
        if (!done) return
        if (todo.repeat == RepeatRule.NONE) return
        val next = when (todo.repeat) {
            RepeatRule.DAILY -> TimeUtils.shiftDays(todo.date, 1)
            RepeatRule.WEEKLY -> TimeUtils.shiftDays(todo.date, 7)
            RepeatRule.MONTHLY -> TimeUtils.shiftMonths(todo.date, 1)
            RepeatRule.NONE -> return
        }
        // Toggling done/undone must not pile up copies of the same future occurrence.
        if (todoDao.countPendingWithTitleOn(todo.title, next) > 0) return
        create(
            title = todo.title,
            date = next,
            note = todo.note,
            priority = todo.priority,
            reminderAt = todo.reminderAt?.let { at -> shiftByDays(at, TimeUtils.daysBetween(todo.date, next)) },
            repeat = todo.repeat
        )
    }

    private fun shiftByDays(millis: Long, days: Long): Long = millis + days * 86_400_000L

    suspend fun toggleDone(id: String) {
        val todo = todoDao.findById(id) ?: return
        setDone(id, !todo.isDone)
    }

    suspend fun moveToDate(id: String, date: Long) =
        todoDao.reschedule(id, TimeUtils.startOfDay(date), System.currentTimeMillis())

    suspend fun setReminder(id: String, enabled: Boolean, at: Long?) {
        todoDao.setReminder(id, enabled, at, System.currentTimeMillis())
        todoDao.findById(id)?.toDomain()?.let { syncAlarm(it) }
    }

    suspend fun moveToTrash(id: String) {
        todoDao.softDelete(id, System.currentTimeMillis())
        reminders?.cancel(id)
    }

    suspend fun restore(id: String) {
        todoDao.restore(id, System.currentTimeMillis())
        todoDao.findById(id)?.toDomain()?.let { syncAlarm(it) }
    }

    suspend fun deleteForever(id: String) {
        todoDao.hardDelete(id)
        reminders?.cancel(id)
    }

    suspend fun emptyTrash() = todoDao.emptyTrash()

    /** Called by the daily maintenance worker; a non-positive window means "keep forever". */
    suspend fun purgeExpiredTrash(retentionDays: Int) {
        if (retentionDays <= 0) return
        val cutoff = System.currentTimeMillis() - retentionDays * 86_400_000L
        todoDao.purgeTrashBefore(cutoff)
    }

    /** A todo wants an alarm only when it is active, unfinished and still in the future. */
    private fun syncAlarm(todo: Todo) {
        val at = todo.reminderAt
        val wanted = todo.reminderEnabled && at != null && !todo.isDone && !todo.isDeleted
        if (wanted) reminders?.schedule(todo) else reminders?.cancel(todo.id)
    }
}
