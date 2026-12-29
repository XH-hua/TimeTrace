package com.timetrace.core.data.repository

import com.timetrace.core.data.local.dao.NoteDao
import com.timetrace.core.data.local.entity.NoteEntity
import com.timetrace.core.data.local.entity.toEntity
import com.timetrace.core.data.local.entity.toDomain
import com.timetrace.core.data.model.Note
import com.timetrace.core.data.security.VaultCrypto
import com.timetrace.core.data.security.VaultRepository
import com.timetrace.core.data.security.VaultStatus
import com.timetrace.core.data.util.Ids
import com.timetrace.core.data.util.PinyinIndex
import com.timetrace.core.data.util.SearchTerms
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Same cap the public search applies; the private matcher must not return more either. */
private const val SEARCH_LIMIT = 200

/**
 * The only path to 隐私备忘录 rows.
 *
 * The database stores ciphertext in `notes.title` / `notes.content` for rows with
 * `isPrivate = 1`; this repository is the layer that turns those bytes back into text when
 * the vault is unlocked, and encrypts them again on the way in. Everything public
 * ([NoteRepository], search, trash, folders, sync) filters those rows out at the DAO, so a
 * locked device cannot even see that a private memo exists.
 *
 * A locked vault is not an error: every read simply yields nothing (or null), which is what
 * the privacy screen renders as 已上锁.
 */
class PrivateNoteRepository(
    private val noteDao: NoteDao,
    private val vault: VaultRepository
) {

    /** A snapshot of the session key, or null when locked. Copied so a concurrent lock()
     *  wiping the original cannot blank a decryption half way through. */
    private fun key(): ByteArray? =
        if (vault.state.value.status == VaultStatus.Unlocked) vault.sessionKey?.copyOf() else null

    private fun aad(noteId: String): ByteArray = noteId.toByteArray(Charsets.UTF_8)

    fun observeNotes(): Flow<List<Note>> = noteDao.observePrivate().map { rows ->
        val key = key() ?: return@map emptyList()
        try { rows.mapNotNull { it.toPrivateDomain(key) } } finally { VaultCrypto.wipe(key) }
    }

    fun observeTrash(): Flow<List<Note>> = noteDao.observePrivateTrash().map { rows ->
        val key = key() ?: return@map emptyList()
        try { rows.mapNotNull { it.toPrivateDomain(key) } } finally { VaultCrypto.wipe(key) }
    }

    fun observeCount(): Flow<Int> = noteDao.observePrivateCount()

    suspend fun getNote(id: String): Note? {
        val row = noteDao.findPrivate(id) ?: return null
        if (!row.note.isPrivate) return null
        val key = key() ?: return null
        return try { row.toPrivateDomain(key) } finally { VaultCrypto.wipe(key) }
    }

    /**
     * Search inside 隐私备忘录 only, mirroring the public search's promise: every word has
     * to match, literally or through pinyin. It decrypts the rows in memory because SQL
     * cannot see inside the ciphertext.
     */
    fun search(query: String): Flow<List<Note>> {
        val words = SearchTerms.words(query)
        if (words.isEmpty()) return flowOf(emptyList())
        return noteDao.observePrivate().map { rows ->
            val key = key() ?: return@map emptyList()
            try {
                rows.asSequence()
                    .mapNotNull { it.toPrivateDomain(key) }
                    .filter { note -> matchesPinyinAware(note, words) }
                    .take(SEARCH_LIMIT)
                    .toList()
            } finally { VaultCrypto.wipe(key) }
        }
    }

    private fun matchesPinyinAware(note: Note, words: List<String>): Boolean {
        var pinyin: PinyinIndex.Entry? = null
        return words.all { word ->
            if (note.title.contains(word, ignoreCase = true) ||
                note.content.contains(word, ignoreCase = true)
            ) {
                true
            } else {
                val entry = pinyin ?: PinyinIndex.Entry(note.title, note.content).also { pinyin = it }
                entry.matches(word.lowercase())
            }
        }
    }

    /** Creates a private memo. Returns null when the vault is locked. */
    suspend fun create(title: String = "", content: String = ""): String? {
        val key = key() ?: return null
        val now = System.currentTimeMillis()
        val id = Ids.newId()
        val note = Note(id = id, title = title, content = content, createdAt = now, updatedAt = now, isPrivate = true)
        val row = try { note.toEntity().encrypted(key) } finally { VaultCrypto.wipe(key) }
        noteDao.upsert(row)
        return id
    }

    /** Autosave for the private editor. Returns false when locked, so the UI can re-prompt. */
    suspend fun save(note: Note): Boolean {
        val write = prepareSave(note) ?: return false
        write()
        return true
    }

    val unlocked: Flow<Boolean> = vault.state.map { it.status == VaultStatus.Unlocked }

    /** Only ciphertext crosses the queue boundary when ON_STOP locks the vault. */
    fun prepareSave(note: Note): (suspend () -> Unit)? {
        val key = key() ?: return null
        val sealedRow = try {
            note.copy(updatedAt = System.currentTimeMillis()).toEntity().encrypted(key)
        } finally {
            key.fill(0)
        }
        return { noteDao.upsert(sealedRow) }
    }

    suspend fun setPinned(id: String, pinned: Boolean) {
        if (vault.state.value.status == VaultStatus.Unlocked) {
            noteDao.setPrivatePinned(id, pinned, System.currentTimeMillis())
        }
    }

    suspend fun setFolder(id: String, folderId: String?) {
        if (vault.state.value.status == VaultStatus.Unlocked) {
            noteDao.setPrivateFolder(id, folderId, System.currentTimeMillis())
        }
    }

    suspend fun moveToTrash(id: String) = noteDao.softDeletePrivate(id, System.currentTimeMillis())

    suspend fun restore(id: String) = noteDao.restorePrivate(id, System.currentTimeMillis())

    suspend fun deleteForever(id: String) = noteDao.hardDeletePrivate(id)

    suspend fun emptyTrash() = noteDao.emptyPrivateTrash()

    /**
     * 设为私密: encrypts an existing public memo and marks the row. Metadata (timestamps,
     * colour, pin) stays as it was — the doc keeps those plaintext on purpose so sorting
     * and the recycle bin still work.
     */
    suspend fun convertOnce(id: String, password: CharArray, authenticated: javax.crypto.Cipher?): Boolean =
        vault.once(password, authenticated) { key ->
            val row = noteDao.findPublic(id)?.note ?: error("备忘不存在")
            check(!row.isDeleted)
            check(noteDao.setPrivate(id, true, VaultCrypto.sealText(key, row.title, aad(id)),
                VaultCrypto.sealText(key, row.content, aad(id)), System.currentTimeMillis()) == 1)
            PinyinIndex.forget(id)
            row.lastSyncedAt != null
        }

    /** 取消私密 is the only explicit path that publishes a decrypted note. */
    suspend fun makePublic(id: String): Boolean {
        val entity = noteDao.findPrivate(id)?.note ?: return false
        val key = key() ?: return false
        return try {
            val title = VaultCrypto.openText(key, entity.title, aad(id)) ?: return false
            val content = VaultCrypto.openText(key, entity.content, aad(id)) ?: return false
            if (vault.state.value.status != VaultStatus.Unlocked) return false
            noteDao.setPrivate(id, false, title, content, System.currentTimeMillis()) == 1
        } finally { VaultCrypto.wipe(key) }
    }

    // ---- plumbing ------------------------------------------------------------------

    private fun NoteEntity.encrypted(key: ByteArray): NoteEntity = copy(
        isPrivate = true,
        title = VaultCrypto.sealText(key, title, aad(id)),
        content = VaultCrypto.sealText(key, content, aad(id)),
        remoteEtag = null,
        lastSyncedAt = null,
        isDirty = true
    )

    private fun com.timetrace.core.data.local.relation.NoteWithTags.toPrivateDomain(key: ByteArray): Note? {
        if (!note.isPrivate) return null
        val title = VaultCrypto.openText(key, note.title, aad(note.id)) ?: return null
        val content = VaultCrypto.openText(key, note.content, aad(note.id)) ?: return null
        return note.copy(title = title, content = content)
            .toDomain(tags.map { it.toDomain() })
    }
}
