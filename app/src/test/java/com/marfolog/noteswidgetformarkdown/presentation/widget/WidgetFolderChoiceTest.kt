package com.marfolog.noteswidgetformarkdown.presentation.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetFolderChoiceTest {

    private val app = "content://com.android.externalstorage.documents/tree/primary%3ANotes"
    private val work = "content://com.android.externalstorage.documents/tree/primary%3AWork"

    @Test
    fun `the screen opens on the choice the widget has now`() {
        assertEquals(FolderChoice.Shared, initialChoice(null))
        assertEquals(FolderChoice.Own, initialChoice(work))
    }

    @Test
    fun `done with the app's folder chosen stores nothing`() {
        assertNull(folderToSave(FolderChoice.Shared, work, app))
    }

    @Test
    fun `done with an own folder stores it`() {
        assertEquals(work, folderToSave(FolderChoice.Own, work, app))
    }

    @Test
    fun `done with an own folder and nothing picked is the app's folder, not a dead end`() {
        assertNull(folderToSave(FolderChoice.Own, null, app))
    }

    @Test
    fun `an own folder that is the app's folder is stored as nothing`() {
        assertNull(folderToSave(FolderChoice.Own, app, app))
    }

    @Test
    fun `a change is told from no change`() {
        assertFalse(folderChanged(null, null))
        assertFalse(folderChanged(work, work))
        assertFalse(folderChanged(work, "content://com.android.externalstorage.documents/tree/primary:Work"))
        assertTrue(folderChanged(null, work))
        assertTrue(folderChanged(work, null))
        assertTrue(folderChanged(work, app))
    }

    @Test
    fun `back keeps a widget that is being added and changes nothing for one already there`() {
        assertTrue(backKeepsWidget(isNewWidget = true))
        assertFalse(backKeepsWidget(isNewWidget = false))
    }

    @Test
    fun `the event says own or shared`() {
        assertEquals("own", folderEventValue(work))
        assertEquals("shared", folderEventValue(null))
    }

    @Test
    fun `a row reads kind and folder`() {
        assertEquals("Note cards · Work", widgetRowText("Note cards", 0, 1, "Work", "Same as the app"))
        assertEquals("Note list · Same as the app", widgetRowText("Note list", 0, 1, null, "Same as the app"))
    }

    @Test
    fun `two widgets of one kind are numbered so Change is not ambiguous`() {
        assertEquals("Note cards 1 · Work", widgetRowText("Note cards", 0, 2, "Work", "Same as the app"))
        assertEquals("Note cards 2 · Same as the app", widgetRowText("Note cards", 1, 2, null, "Same as the app"))
    }

    @Test
    fun `a row says why an own folder cannot be read`() {
        assertEquals(
            "Note list · Work · folder not found",
            widgetRowText("Note list", 0, 1, "Work", "Same as the app", problem = "folder not found")
        )
        assertEquals(
            "Note cards 2 · Work · access lost",
            widgetRowText("Note cards", 1, 2, "Work", "Same as the app", problem = "access lost")
        )
        assertEquals("Note list · Work", widgetRowText("Note list", 0, 1, "Work", "Same as the app", problem = null))
    }

    @Test
    fun `a widget is titled with its number only when there are several of its kind`() {
        assertEquals("Note cards", widgetTitle("Note cards", 0, 1))
        assertEquals("Note cards 2", widgetTitle("Note cards", 1, 2))
    }
}
