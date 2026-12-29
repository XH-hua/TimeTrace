package com.timetrace.feature.note

import com.timetrace.core.data.model.Folder
import com.timetrace.core.data.model.NoteColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow

internal enum class SaveState { IDLE, SAVING, SAVED, FAILED }

internal sealed interface EditorModel {
    // Only existing public notes may address plaintext reading and read-only preferences.
    val preferenceId: String? get() = null
    val title: StateFlow<String>
    val content: StateFlow<String>
    val isPinned: StateFlow<Boolean>
    val isArchived: StateFlow<Boolean>
    val color: StateFlow<NoteColor>
    val folderId: StateFlow<String?>
    val folders: StateFlow<List<Folder>>
    val createdAt: StateFlow<Long>
    val updatedAt: StateFlow<Long>
    val saveState: StateFlow<SaveState>
    fun onTitleChange(value: String)
    fun onContentChange(value: String)
    fun setArchived(archived: Boolean)
    fun togglePin()
    fun setColor(color: NoteColor)
    fun setFolder(folderId: String?)
    fun flush(onSaved: () -> Unit = {}): Job
    fun delete(onDeleted: () -> Unit): Job
}
