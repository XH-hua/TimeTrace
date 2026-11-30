package com.timetrace.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.settings.NoteListTime
import com.timetrace.core.data.settings.SettingsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the folder chip row is currently filtering by. */
sealed interface FolderFilter {
    /** 全部 */
    data object All : FolderFilter

    /** 未分类 — no folder, or a folder that has since been deleted. */
    data object Unfiled : FolderFilter

    data class In(val folderId: String) : FolderFilter
}

@OptIn(ExperimentalCoroutinesApi::class)
class NoteListViewModel(
    private val noteRepository: NoteRepository,
    private val settingsRepository: SettingsRepository,
    private val folderRepository: FolderRepository
) : ViewModel() {

    private val preferences: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _filter = MutableStateFlow<FolderFilter>(FolderFilter.All)
    val filter: StateFlow<FolderFilter> = _filter.asStateFlow()

    val folders: StateFlow<List<Folder>> = folderRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Folder names by id, for the badge on a card shown under 全部. */
    val folderNames: StateFlow<Map<String, String>> = folders
        .map { list -> list.associate { it.id to it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val notes: StateFlow<List<Note>> = combine(
        preferences.map { it.noteSort }.distinctUntilChanged(),
        _filter,
        folders
    ) { sort, filter, folderList -> Triple(sort, filter, folderList) }
        .flatMapLatest { (sort, filter, folderList) ->
            // Filtering in memory rather than in SQL: the list is already capped and this
            // avoids three more sort-specific queries, and it lets a memo whose folder was
            // deleted on another device fall back to 未分类 instead of vanishing.
            val known = folderList.map { it.id }.toSet()
            noteRepository.observeNotes(sort).map { all ->
                when (filter) {
                    FolderFilter.All -> all
                    FolderFilter.Unfiled ->
                        all.filter { it.folderId == null || it.folderId !in known }
                    is FolderFilter.In -> all.filter { it.folderId == filter.folderId }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val layout: StateFlow<NoteLayout> = preferences
        .map { it.noteLayout }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NoteLayout.WATERFALL)

    val sort: StateFlow<NoteSort> = preferences
        .map { it.noteSort }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NoteSort.UPDATED_DESC)

    /** 设置 · 列表显示时间 — whether a card prints 修改时间 or 创建时间. */
    val listTime: StateFlow<NoteListTime> = preferences
        .map { it.noteListTime }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, NoteListTime.UPDATED)

    val trashCount: StateFlow<Int> = noteRepository.observeTrashCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    fun setLayout(layout: NoteLayout) = viewModelScope.launch {
        settingsRepository.setNoteLayout(layout)
    }

    fun setSort(sort: NoteSort) = viewModelScope.launch {
        settingsRepository.setNoteSort(sort)
    }

    fun setFolderFilter(filter: FolderFilter) {
        _filter.value = filter
    }

    fun createFolder(name: String) = viewModelScope.launch {
        folderRepository.create(name)
        _messages.tryEmit("已创建文件夹")
    }

    fun renameFolder(id: String, name: String) = viewModelScope.launch {
        folderRepository.rename(id, name)
    }

    fun deleteFolder(id: String) = viewModelScope.launch {
        folderRepository.delete(id)
        if (_filter.value == FolderFilter.In(id)) _filter.value = FolderFilter.All
        _messages.tryEmit("已删除文件夹，其中的备忘回到未分类")
    }

    fun togglePin(id: String) = viewModelScope.launch { noteRepository.togglePin(id) }

    /**
     * 移动到文件夹 straight from the list's long-press menu, with the same semantics as
     * the editor: null means 未分类. Without this entry point a memo could only be moved
     * from inside the editor, which made the whole folder model look read-only.
     */
    fun setFolder(id: String, folderId: String?) = viewModelScope.launch {
        noteRepository.setFolder(id, folderId)
        val name = folderId?.let { target -> folders.value.firstOrNull { it.id == target }?.name }
        _messages.tryEmit(if (name != null) "已移动到「$name」" else "已移到未分类")
    }

    fun moveToTrash(id: String) = viewModelScope.launch {
        noteRepository.moveToTrash(id)
        _messages.tryEmit("已移入回收站")
    }

    fun setArchived(id: String, archived: Boolean) = viewModelScope.launch {
        noteRepository.setArchived(id, archived)
        _messages.tryEmit(if (archived) "已归档" else "已取消归档")
    }
}
