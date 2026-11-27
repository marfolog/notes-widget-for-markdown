package com.marfolog.noteswidgetformarkdown.presentation.setup

import com.marfolog.noteswidgetformarkdown.presentation.widget.OpenWith
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotesAppProblemTest {

    @Test
    fun `an app that is not installed is the problem`() {
        assertEquals(NotesAppProblemKind.NotInstalled, notesAppProblem(false, false, true, OpenWith.Markor))
    }

    @Test
    fun `not installed wins over the database version`() {
        assertEquals(NotesAppProblemKind.NotInstalled, notesAppProblem(false, true, true, OpenWith.Logseq))
    }

    @Test
    fun `Logseq as the database version is the problem`() {
        assertEquals(NotesAppProblemKind.LogseqDatabase, notesAppProblem(true, true, true, OpenWith.Logseq))
    }

    @Test
    fun `the database flag only matters for Logseq`() {
        assertNull(notesAppProblem(true, true, true, OpenWith.Markor))
    }

    @Test
    fun `no editor at all is the problem for a choice that is no particular app`() {
        assertEquals(NotesAppProblemKind.NoEditorAtAll, notesAppProblem(null, false, false, OpenWith.DefaultApp))
    }

    @Test
    fun `a particular installed app is fine even when no editor is found`() {
        assertNull(notesAppProblem(true, false, false, OpenWith.Obsidian))
    }

    @Test
    fun `an editor on the phone means no problem`() {
        assertNull(notesAppProblem(null, false, true, OpenWith.AskEveryTime))
        assertNull(notesAppProblem(true, false, true, OpenWith.Logseq))
    }
}
