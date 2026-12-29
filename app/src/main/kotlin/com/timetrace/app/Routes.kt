package com.timetrace.app

/** Navigation graph route names. */
object Routes {
    const val NOTES = "notes"
    const val TODOS = "todos"
    const val FOCUS = "focus"
    const val FOCUS_HISTORY = "focus_history"
    const val STATS = "stats"
    const val SETTINGS = "settings"

    const val NOTE_EDITOR = "note_editor"
    const val NOTE_SEARCH = "note_search"
    const val NOTE_TRASH = "note_trash"
    const val NOTE_ARCHIVE = "note_archive"
    const val FOLDER_MANAGER = "folder_manager"
    const val PRIVACY = "privacy"
    const val PRIVATE_EDITOR = "private_editor"
    const val TODO_TRASH = "todo_trash"
    const val TODO_EDITOR = "todo_editor"

    const val ARG_BODY_OFFSET = "bodyOffset"
    const val ARG_NOTE_ID = "noteId"
    const val ARG_TODO_ID = "todoId"
    const val ARG_DATE = "date"

    /** Folder a brand-new memo should be filed under (the chip selected on the list). */
    const val ARG_FOLDER_ID = "folderId"

    val tabs = listOf(NOTES, TODOS, FOCUS, STATS)

    fun noteEditor(noteId: String?, folderId: String? = null, bodyOffset: Int? = null): String {
        val params = buildList {
            if (noteId != null) add("$ARG_NOTE_ID=$noteId")
            if (noteId != null && bodyOffset != null) add("$ARG_BODY_OFFSET=$bodyOffset")
            // Only meaningful when creating: an existing memo's folder is read from the
            // database, and sending a stale one would only invite the two to disagree.
            if (noteId == null && folderId != null) add("$ARG_FOLDER_ID=$folderId")
        }
        return if (params.isEmpty()) NOTE_EDITOR else "$NOTE_EDITOR?" + params.joinToString("&")
    }

    fun todoEditor(todoId: String?, date: Long) =
        if (todoId == null) "$TODO_EDITOR?$ARG_DATE=$date"
        else "$TODO_EDITOR?$ARG_TODO_ID=$todoId&$ARG_DATE=$date"

    /** 私密备忘沿用 [ARG_NOTE_ID]: it is the same identity, just a different page. */
    fun privateEditor(noteId: String? = null) = if (noteId == null) PRIVATE_EDITOR else "$PRIVATE_EDITOR?$ARG_NOTE_ID=$noteId"
}
