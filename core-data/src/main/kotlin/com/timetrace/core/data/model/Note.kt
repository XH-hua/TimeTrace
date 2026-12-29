package com.timetrace.core.data.model

/** Persisted as a legacy preset index or an opaque ARGB integer. */
@JvmInline
value class NoteColor(val raw: Int) {
    val isNone: Boolean get() = raw == 0
    val isPreset: Boolean get() = raw in 1 until entries.size
    val isCustom: Boolean get() = isOpaqueArgb(raw)
    val presetIndex: Int? get() = raw.takeIf { it in entries.indices }
    val customArgb: Int? get() = raw.takeIf { isCustom }
    /** Backwards-compatible ordinal for presets (0..6); -1 for custom colors. */
    val ordinal: Int get() = presetIndex ?: -1

    companion object {
        val NONE = NoteColor(0)
        val RED = NoteColor(1)
        val ORANGE = NoteColor(2)
        val YELLOW = NoteColor(3)
        val GREEN = NoteColor(4)
        val BLUE = NoteColor(5)
        val PURPLE = NoteColor(6)

        val entries: List<NoteColor> = listOf(NONE, RED, ORANGE, YELLOW, GREEN, BLUE, PURPLE)

        fun custom(argb: Int): NoteColor = NoteColor(argb or (0xFF shl 24))

        fun isOpaqueArgb(raw: Int): Boolean = ((raw ushr 24) and 0xFF) == 0xFF

        fun isValidRaw(raw: Int): Boolean = raw in entries.indices || isOpaqueArgb(raw)

        fun fromRaw(raw: Int): NoteColor = when {
            raw in entries.indices -> entries[raw]
            isOpaqueArgb(raw) -> NoteColor(raw)
            else -> NONE
        }
    }
}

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
