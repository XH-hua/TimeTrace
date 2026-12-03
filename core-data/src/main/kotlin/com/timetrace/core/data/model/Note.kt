package com.timetrace.core.data.model

/** Colour mark shown on a note card. Persisted as its [ordinal]. */
enum class NoteColor { NONE, RED, ORANGE, YELLOW, GREEN, BLUE, PURPLE }

/** Ordering options offered by the memo list. */
enum class NoteSort { UPDATED_DESC, CREATED_DESC, TITLE_ASC }

/**
 * A memo. This is the domain model the UI consumes; the Room row shape lives in
 * [com.timetrace.core.data.local.entity.NoteEntity].
 */
data class Note(
    val id: String,
    val title: String = "",
    val content: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val reminderAt: Long? = null,
    val color: NoteColor = NoteColor.NONE,
    /** Owning folder, or null for 未分类. */
    val folderId: String? = null,
    /**
     * A private memo: [title] and [content] are ciphertext on disk and only the privacy
     * page can read them. Every public query filters these rows out.
     */
    val isPrivate: Boolean = false,
    val tags: List<Tag> = emptyList()
) {
    /** First non-blank line of the body, for the card summary. */
    val summary: String
        get() = content.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && it != title.trim() }
            .orEmpty()

    val displayTitle: String
        get() = title.ifBlank { summary.take(40).ifBlank { "无标题" } }
}
