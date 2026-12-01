package com.marfolog.noteswidgetformarkdown.presentation.widget

import com.marfolog.noteswidgetformarkdown.domain.model.FolderNotFoundException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetFolderProblemTest {

    @Test
    fun `a folder that is gone is told apart by its type, not by its message`() {
        assertEquals(WidgetState.FolderMissing, widgetStateForFailure(FolderNotFoundException("anything at all")))
    }

    @Test
    fun `lost access still leads to the permission state`() {
        assertEquals(WidgetState.PermissionLost, widgetStateForFailure(SecurityException("denied")))
        assertEquals(WidgetState.PermissionLost, widgetStateForFailure(IllegalStateException("Folder permission was revoked")))
    }

    @Test
    fun `any other failure is shown as it is`() {
        assertEquals(WidgetState.Error("boom"), widgetStateForFailure(IllegalStateException("boom")))
        assertEquals(WidgetState.Error("Unknown error"), widgetStateForFailure(RuntimeException()))
        // A message that merely says "not found" is not the typed error.
        assertEquals(WidgetState.Error("Folder not found"), widgetStateForFailure(IllegalStateException("Folder not found")))
    }

    @Test
    fun `a gone folder and lost access lead to where the folder is chosen, a plain error does not`() {
        assertTrue(WidgetState.FolderMissing.opensFolderFix())
        assertTrue(WidgetState.PermissionLost.opensFolderFix())
        assertTrue(WidgetState.Uninitialized.opensFolderFix())
        assertTrue(WidgetState.Empty(EmptyHint.NoMarkdown).opensFolderFix())
        assertFalse(WidgetState.Empty(EmptyHint.EmptyFolder).opensFolderFix())
        assertFalse(WidgetState.Error("boom").opensFolderFix())
        assertFalse(WidgetState.Success(emptyList()).opensFolderFix())
    }
}
