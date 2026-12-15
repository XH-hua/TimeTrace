package com.timetrace.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.Tag
import com.timetrace.core.data.model.Todo
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.TagRepository
import com.timetrace.core.data.repository.TodoRepository
import com.timetrace.core.data.settings.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Result filter on the search screen: 筛选器 · 类型 from the design doc. */
enum class SearchFilter { ALL, NOTES, TODOS }

/**
 * Search hits plus the query that produced them.
 *
 * [query] is what keeps the list honest. Hits arrive asynchronously, so the screen has
 * to be able to tell whether the list it is holding belongs to the text currently in
 * the field. Without that check the previous query's hits leak into the new one — and
 * because the very first query was the empty one, which the repository answers with
 * the whole library, typing a single character flashed every memo and todo on screen
 * for a moment before the real hits replaced them.
 */
data class SearchResults(
    val query: String = "",
    /** Tag the hits were filtered by, or null for 全部. Part of the identity for the
     *  same reason as [query]: a stale list must never be shown as the current one. */
    val tag: String? = null,
    val notes: List<Note> = emptyList(),
    val todos: List<Todo> = emptyList()
) {
    val isEmpty: Boolean get() = notes.isEmpty() && todos.isEmpty()
    val total: Int get() = notes.size + todos.size
}

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModel(
    noteRepository: NoteRepository,
    todoRepository: TodoRepository,
    tagRepository: TagRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filter = MutableStateFlow(SearchFilter.ALL)
    val filter: StateFlow<SearchFilter> = _filter.asStateFlow()

    val history: StateFlow<List<String>> = settingsRepository.searchHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Tag the results are narrowed to; null means every tag. */
    private val _tag = MutableStateFlow<String?>(null)
    val tag: StateFlow<String?> = _tag.asStateFlow()

    val tags: StateFlow<List<Tag>> = tagRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * One query per keystroke, each cancelling the last. Deliberately not debounced:
     * the database is local and small, and holding hits back for a fixed delay is
     * exactly what used to leave a stale list sitting under freshly typed text.
     */
    val results: StateFlow<SearchResults> = combine(_query, _filter, _tag) { q, f, t ->
        Triple(q.trim(), f, t)
    }
        .flatMapLatest { (q, f, tag) ->
            if (q.isEmpty()) {
                // Never hand the repository an empty query: it reads that as "everything".
                flowOf(SearchResults(query = q, tag = tag))
            } else {
                val notes: Flow<List<Note>> = if (f == SearchFilter.TODOS) {
                    flowOf(emptyList())
                } else {
                    noteRepository.search(q, tag)
                }
                val todos: Flow<List<Todo>> = if (f == SearchFilter.NOTES) {
                    flowOf(emptyList())
                } else {
                    todoRepository.search(q, tag)
                }
                combine(notes, todos) { n, t -> SearchResults(query = q, tag = tag, notes = n, todos = t) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchResults())

    fun onQueryChange(value: String) { _query.value = value }

    fun onFilterChange(filter: SearchFilter) { _filter.value = filter }

    fun onTagChange(tag: String?) { _tag.value = tag }

    /**
     * Records a term once the user acts on it — submits the field or opens a hit —
     * rather than on every keystroke. Search history was previously never written to,
     * so 搜索历史 stayed empty forever.
     */
    fun commitQuery(term: String = _query.value) {
        val q = term.trim()
        if (q.isEmpty()) return
        viewModelScope.launch { settingsRepository.addSearchHistory(q) }
    }

    fun clearHistory() {
        viewModelScope.launch { settingsRepository.clearSearchHistory() }
    }

    fun useHistory(term: String) {
        _query.value = term
        commitQuery(term)
    }
}
