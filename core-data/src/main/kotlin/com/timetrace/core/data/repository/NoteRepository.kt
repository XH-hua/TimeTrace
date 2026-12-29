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
import com.timetrace.core.data.util.PinyinIndex
import com.timetrace.core.data.util.SearchTerms
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Same cap the SQL search applies; the in-memory path must not return more. */
private const val SEARCH_LIMIT = 200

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
        val row = noteDao.findPublic(id) ?: return null
        return row.note.toDomain(row.tags.map { it.toDomain() })
    }

    /**
     * Multi-word search over title and body; the UI highlights the hits. Every word must
     * match (AND), optionally restricted to a single [tag].
     *
     * A blank query returns nothing on purpose: handing back the whole library from a
     * search call is exactly what once made the search screen flash every memo.
     *
     * Hanzi-only queries keep the SQL path. Anything containing ASCII letters goes through
     * [observeSearchable] instead, because the SQL `LIKE` cannot see `hyjl` in 「会议记录」;
     * that matcher checks the literal text and [Pinyin] for each word.
     */
    fun search(query: String, tag: String? = null): Flow<List<Note>> {
        val words = SearchTerms.words(query)
        if (words.isEmpty()) return flowOf(emptyList())
        if (!SearchTerms.hasLetters(query)) {
            val slots = SearchTerms.slots(query)
            return noteDao.search(slots[0], slots[1], slots[2], slots[3], tag.orEmpty()).map { rows ->
                rows.map { it.note.toDomain(it.tags.map { tagRow -> tagRow.toDomain() }) }
            }
        }
        return noteDao.observeSearchable().map { rows ->
            rows.asSequence()
                .map { it.note.toDomain(it.tags.map { tagRow -> tagRow.toDomain() }) }
                .filter { note ->
                    (tag.isNullOrEmpty() || note.tags.any { it.name == tag }) &&
                        matchesPinyinAware(note, words)
                }
                .take(SEARCH_LIMIT)
                .toList()
        }
    }

    /**
     * One word matches when it appears literally, or when it is a substring of the memo's
     * pinyin initials / full pinyin. The pinyin entry is built lazily and cached, so a
     * library of Chinese memos only pays for the conversion when a letter query arrives.
     */
    private fun matchesPinyinAware(note: Note, words: List<String>): Boolean {
        var pinyin: PinyinIndex.Entry? = null
        return words.all { word ->
            if (note.title.contains(word, ignoreCase = true) ||
                note.content.contains(word, ignoreCase = true)
            ) {
                true
            } else {
                val entry = pinyin ?: PinyinIndex.of(
                    note.id, note.updatedAt, note.title, note.content
                ).also { pinyin = it }
                entry.matches(word.lowercase())
            }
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
        noteDao.savePublic(note.copy(updatedAt = System.currentTimeMillis()).toEntity())
        setTags(note.id, note.tags.map { it.name })
    }

    /** Moves a memo into a folder, or to 未分类 when [folderId] is null. */
    suspend fun setFolder(id: String, folderId: String?) {
        noteDao.setFolder(id, folderId, System.currentTimeMillis())
    }

    suspend fun rename(id: String, title: String) {
        val row = noteDao.findPublic(id) ?: return
        noteDao.savePublic(row.note.copy(title = title.trim(), updatedAt = System.currentTimeMillis(), isDirty = true))
    }

    suspend fun setColor(id: String, color: NoteColor) {
        val current = noteDao.findPublicEntity(id) ?: return
        noteDao.savePublic(current.copy(color = color.ordinal, updatedAt = System.currentTimeMillis(), isDirty = true))
    }

    suspend fun togglePin(id: String) {
        val current = noteDao.findPublicEntity(id) ?: return
        noteDao.setPinned(id, !current.isPinned, System.currentTimeMillis())
    }

    suspend fun setPinned(id: String, pinned: Boolean) {
        val current = noteDao.findPublicEntity(id) ?: return
        if (current.isPinned != pinned) noteDao.setPinned(id, pinned, System.currentTimeMillis())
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
