package com.timetrace.core.data.repository

import com.timetrace.core.data.local.dao.NoteDao
import com.timetrace.core.data.local.dao.TagDao
import com.timetrace.core.data.local.entity.NoteTagCrossRef
import com.timetrace.core.data.local.entity.toDomain
import com.timetrace.core.data.local.entity.toEntity
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.model.NoteColor
import com.timetrace.core.data.model.NoteSort
import com.timetrace.core.data.util.Ids
import com.timetrace.core.data.util.SearchTerms
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Single source of truth for memos. Mirrors the 备忘录 section of the design doc. */
class NoteRepository(
    private val noteDao: NoteDao,
    private val tagDao: TagDao
) {

    fun observeNotes(sort: NoteSort): Flow<List<Note>> {
        val source = when (sort) {
            NoteSort.UPDATED_DESC -> noteDao.observeActiveByUpdated()
            NoteSort.CREATED_DESC -> noteDao.observeActiveByCreated()
            NoteSort.TITLE_ASC -> noteDao.observeActiveByTitle()
        }
        return source.map { rows -> rows.map { it.note.toDomain(it.tags.map { tag -> tag.toDomain() }) } }
    }

    fun observeArchived(): Flow<List<Note>> =
        noteDao.observeArchived().map { rows ->
            rows.map { it.note.toDomain(it.tags.map { tag -> tag.toDomain() }) }
        }

    fun observeTrash(): Flow<List<Note>> =
        noteDao.observeTrash().map { rows ->
            rows.map { it.note.toDomain(it.tags.map { tag -> tag.toDomain() }) }
        }

    fun observeTrashCount(): Flow<Int> = noteDao.observeTrashCount()

    fun observeNote(id: String): Flow<Note?> =
        noteDao.observeById(id).map { row ->
            row?.note?.toDomain(row.tags.map { it.toDomain() })
        }

    suspend fun getNote(id: String): Note? {
        val row = noteDao.findWithTags(id) ?: return null
        return row.note.toDomain(row.tags.map { it.toDomain() })
    }

    /**
     * Multi-word search over title and body; the UI highlights the hits. Every word must
     * match (AND), optionally restricted to a single [tag].
     *
     * A blank query returns nothing on purpose: handing back the whole library from a
     * search call is exactly what once made the search screen flash every memo.
     */
    fun search(query: String, tag: String? = null): Flow<List<Note>> {
        if (SearchTerms.words(query).isEmpty()) return flowOf(emptyList())
        val slots = SearchTerms.slots(query)
        return noteDao.search(slots[0], slots[1], slots[2], slots[3], tag.orEmpty()).map { rows ->
            rows.map { it.note.toDomain(it.tags.map { tagRow -> tagRow.toDomain() }) }
        }
    }

    suspend fun create(title: String = "", content: String = ""): String {
        val now = System.currentTimeMillis()
        val id = Ids.newId()
        noteDao.upsert(
            Note(id = id, title = title, content = content, createdAt = now, updatedAt = now).toEntity()
        )
        return id
    }

    /** Autosave entry point: called on every debounce tick of the editor. */
    suspend fun save(note: Note) {
        noteDao.upsert(note.copy(updatedAt = System.currentTimeMillis()).toEntity())
        setTags(note.id, note.tags.map { it.name })
    }

    /** Moves a memo into a folder, or to 未分类 when [folderId] is null. */
    suspend fun setFolder(id: String, folderId: String?) {
        noteDao.setFolder(id, folderId, System.currentTimeMillis())
    }

    suspend fun setColor(id: String, color: NoteColor) {
        val current = noteDao.findById(id) ?: return
        noteDao.upsert(current.copy(color = color.ordinal, updatedAt = System.currentTimeMillis(), isDirty = true))
    }

    suspend fun togglePin(id: String) {
        val current = noteDao.findById(id) ?: return
        noteDao.setPinned(id, !current.isPinned, System.currentTimeMillis())
    }

    suspend fun setArchived(id: String, archived: Boolean) =
        noteDao.setArchived(id, archived, System.currentTimeMillis())

    suspend fun moveToTrash(id: String) = noteDao.softDelete(id, System.currentTimeMillis())

    suspend fun restore(id: String) = noteDao.restore(id, System.currentTimeMillis())

    suspend fun deleteForever(id: String) = noteDao.hardDelete(id)

    suspend fun emptyTrash() = noteDao.emptyTrash()

    /** Called by the daily maintenance worker. */
    suspend fun purgeExpiredTrash(retentionDays: Int) {
        if (retentionDays <= 0) return
        val cutoff = System.currentTimeMillis() - retentionDays * 86_400_000L
        noteDao.purgeTrashBefore(cutoff)
    }

    /** Resolves tag names into rows (creating unknown ones) and rewires the join table. */
    suspend fun setTags(noteId: String, tagNames: List<String>) {
        tagDao.clearNoteTags(noteId)
        val now = System.currentTimeMillis()
        tagNames.map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .forEach { name ->
                val existing = tagDao.findByName(name)
                val tagId = existing?.id ?: Ids.newId().also {
                    tagDao.upsert(
                        com.timetrace.core.data.local.entity.TagEntity(
                            id = it,
                            name = name,
                            color = 0,
                            createdAt = now,
                            updatedAt = now,
                            isDeleted = false,
                            deletedAt = null
                        )
                    )
                }
                tagDao.linkNoteTag(NoteTagCrossRef(noteId = noteId, tagId = tagId))
            }
    }
}
