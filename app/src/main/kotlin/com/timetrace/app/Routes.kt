package com.timetrace.app

/** Navigation graph route names. */
object Routes {
    const val NOTES = "notes"
    const val TODOS = "todos"
    const val FOCUS = "focus"
    const val STATS = "stats"
    const val SETTINGS = "settings"

    const val NOTE_EDITOR = "note_editor"
    const val NOTE_SEARCH = "note_search"
    const val NOTE_TRASH = "note_trash"
    const val TODO_EDITOR = "todo_editor"

    const val ARG_NOTE_ID = "noteId"
    const val ARG_TODO_ID = "todoId"
    const val ARG_DATE = "date"

    val tabs = listOf(NOTES, TODOS, FOCUS, STATS)

    fun noteEditor(noteId: String?) =
        if (noteId == null) NOTE_EDITOR else "$NOTE_EDITOR?$ARG_NOTE_ID=$noteId"

    fun todoEditor(todoId: String?, date: Long) =
        if (todoId == null) "$TODO_EDITOR?$ARG_DATE=$date"
        else "$TODO_EDITOR?$ARG_TODO_ID=$todoId&$ARG_DATE=$date"
}
