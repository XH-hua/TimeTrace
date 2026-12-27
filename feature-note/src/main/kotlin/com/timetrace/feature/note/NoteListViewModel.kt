package com.timetrace.feature.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.repository.FolderRepository
import com.timetrace.core.data.repository.NoteRepository
import com.timetrace.core.data.repository.PrivateNoteRepository
import com.timetrace.core.data.security.VaultRepository
import com.timetrace.core.data.security.VaultStatus
import com.timetrace.core.data.settings.AppSettings
import com.timetrace.core.data.settings.NoteLayout
import com.timetrace.core.data.settings.NoteListTime
import com.timetrace.core.data.settings.SettingsRepository
import com.timetrace.core.data.sync.SyncStatus
import com.timetrace.core.data.sync.SyncStatusRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import com.timetrace.core.ui.components.AppMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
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
    private val folderRepository: FolderRepository,
    // 设为私密 needs both: the vault for "is the session key in memory", the private
    // repository for the seal itself. Kept on the ViewModel rather than the screen so the
    // unlocked check and the failure share one message.
    private val privateNoteRepository: PrivateNoteRepository,
    private val vault: VaultRepository,
    /**
     * 坚果云 backlog for the top chrome's sync line. A projection in core-data rather than
     * feature-sync's SyncRepository, so this module never touches the WebDAV client.
     */
    private val syncStatusRepository: SyncStatusRepository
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

    /** Whether 坚果云 is set up, when it last ran, and how many rows still owe an upload. */
    val syncStatus: StateFlow<SyncStatus> = syncStatusRepository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncStatus())

    /**
     * True while the top chrome's sync line is running. Kept on the ViewModel rather than
     * in the screen: the request has to finish even if the user opens a memo (or another
     * tab) while it is in flight, and a composition-scoped coroutine would be cancelled
     * the moment this screen left the frame.
     */
    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing.asStateFlow()

    /**
     * Runs the manual sync handed in by the app shell and reports the outcome through the
     * same snackbar channel as the other list actions.
     *
     * [sync] is a parameter instead of a constructor dependency because SyncRepository
     * lives in feature-sync, which this module must not depend on — the app wires the two
     * together. Re-entrant taps are ignored rather than queued: two concurrent runs
     * against a rate-limited WebDAV account would just race each other.
     */
    fun syncNow(sync: suspend () -> String) {
        if (_syncing.value) return
        _syncing.value = true
        viewModelScope.launch {
            try {
                try {
                    publishMessage(sync())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    _messages.tryEmit(AppMessage("同步失败，请检查网络和坚果云设置后重试", isError = true))
                }
            } finally {
                _syncing.value = false
            }
        }
    }

    val trashCount: StateFlow<Int> = noteRepository.observeTrashCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _messages = MutableSharedFlow<AppMessage>(extraBufferCapacity = 4)
    val messages: SharedFlow<AppMessage> = _messages

    private fun publishMessage(text: String) {
        _messages.tryEmit(AppMessage(text))
    }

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
        publishMessage("已创建文件夹")
    }

    fun renameFolder(id: String, name: String) = viewModelScope.launch {
        folderRepository.rename(id, name)
    }

    fun deleteFolder(id: String) = viewModelScope.launch {
        folderRepository.delete(id)
        if (_filter.value == FolderFilter.In(id)) _filter.value = FolderFilter.All
        publishMessage("已删除文件夹，其中的备忘回到未分类")
    }

    fun togglePin(id: String) = viewModelScope.launch { noteRepository.togglePin(id) }

    fun setPinned(ids: Collection<String>, pinned: Boolean) = viewModelScope.launch {
        ids.forEach { noteRepository.setPinned(it, pinned) }
        publishMessage(if (pinned) "已置顶所选便签" else "已取消置顶")
    }

    fun moveToTrash(ids: Collection<String>) = viewModelScope.launch {
        ids.forEach { noteRepository.moveToTrash(it) }
        publishMessage("已将 ${ids.size} 条便签移入回收站")
    }

    /**
     * 移动到文件夹 straight from the list's long-press menu, with the same semantics as
     * the editor: null means 未分类. Without this entry point a memo could only be moved
     * from inside the editor, which made the whole folder model look read-only.
     */
    fun setFolder(id: String, folderId: String?) = viewModelScope.launch {
        noteRepository.setFolder(id, folderId)
        val name = folderId?.let { target -> folders.value.firstOrNull { it.id == target }?.name }
        publishMessage(if (name != null) "已移动到「$name」" else "已移到未分类")
    }

    fun renameNote(id: String, title: String) = viewModelScope.launch {
        if (id !in settingsRepository.settings.first().readOnlyNoteIds) noteRepository.rename(id, title)
        publishMessage("便签名称已更新")
    }

    fun moveToTrash(id: String) = viewModelScope.launch {
        noteRepository.moveToTrash(id)
        publishMessage("已移入回收站")
    }

    /**
     * 设为私密 straight from the long-press menu: the memo's text is sealed under the vault
     * key, so from then on it is only reachable through 隐私备忘录 and drops out of this list.
     *
     * A locked vault is not an error the screen can recover from — the caller has to go
     * unlock it first — and [PrivateNoteRepository.makePrivate] returns false for the same
     * reason, so both paths print the same hint.
     */
    fun makePrivate(id: String) = viewModelScope.launch {
        when (vault.state.value.status) {
            VaultStatus.NotConfigured -> {
                publishMessage("请先在隐私备忘录里设置口令")
                return@launch
            }
            VaultStatus.Locked -> {
                publishMessage("请先在隐私备忘录里解锁")
                return@launch
            }
            VaultStatus.Unlocked -> Unit
        }
        if (privateNoteRepository.makePrivate(id)) {
            publishMessage("已设为私密")
        } else {
            // The session key vanished between the check and the seal (auto-lock on
            // background, for one), which is exactly the same user-facing situation.
            publishMessage("请先在隐私备忘录里解锁")
        }
    }

    fun setArchived(id: String, archived: Boolean) = viewModelScope.launch {
        noteRepository.setArchived(id, archived)
        publishMessage(if (archived) "已归档" else "已取消归档")
    }
}
