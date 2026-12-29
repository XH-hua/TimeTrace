package com.timetrace.app

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The editor route carries two optional arguments, and getting the composition wrong is
 * invisible until the screen opens without them. 新建 under a folder chip is exactly the
 * case that used to lose its folder, so pin the URL shapes down here.
 */
class RoutesTest {
    @Test
    fun newPrivateMemoHasNoArguments() {
        assertEquals("private_editor", Routes.privateEditor(null))
    }

    @Test
    fun existingPrivateMemoCarriesItsId() {
        assertEquals("private_editor?noteId=note-1", Routes.privateEditor("note-1"))
    }


    @Test
    fun newMemoUnderAFolderCarriesTheFolderId() {
        assertEquals("note_editor?folderId=folder-1", Routes.noteEditor(null, "folder-1"))
    }

    @Test
    fun newMemoFromAllOrUnfiledHasNoArguments() {
        assertEquals("note_editor", Routes.noteEditor(null))
    }

    @Test
    fun existingMemoOnlyCarriesItsId() {
        assertEquals("note_editor?noteId=note-1", Routes.noteEditor("note-1"))
        // An existing memo's home is read from the row; a folder argument would only
        // invite the route and the database to disagree.
        assertEquals("note_editor?noteId=note-1", Routes.noteEditor("note-1", "folder-1"))
    }

    @Test
    fun newMemoWithoutAFolderStillOpensTheEditor() {
        assertEquals(Routes.NOTE_EDITOR, Routes.noteEditor(null, null))
    }
}
