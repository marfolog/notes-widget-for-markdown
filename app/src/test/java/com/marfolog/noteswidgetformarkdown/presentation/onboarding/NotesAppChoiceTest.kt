package com.marfolog.noteswidgetformarkdown.presentation.onboarding

import com.marfolog.noteswidgetformarkdown.presentation.widget.OpenWith
import org.junit.Assert.assertEquals
import org.junit.Test

class NotesAppChoiceTest {

    @Test
    fun `installed apps keep their order and another app comes last`() {
        assertEquals(
            listOf(OpenWith.Obsidian, OpenWith.Markor, OpenWith.Logseq, OpenWith.DefaultApp),
            NotesAppChoice.offered(listOf(OpenWith.Obsidian, OpenWith.Markor, OpenWith.Logseq), logseqDatabase = false)
        )
    }

    @Test
    fun `Logseq is left out when it is the database version`() {
        assertEquals(
            listOf(OpenWith.Markor, OpenWith.DefaultApp),
            NotesAppChoice.offered(listOf(OpenWith.Markor, OpenWith.Logseq), logseqDatabase = true)
        )
    }

    @Test
    fun `the database flag changes nothing without Logseq`() {
        assertEquals(
            listOf(OpenWith.Obsidian, OpenWith.DefaultApp),
            NotesAppChoice.offered(listOf(OpenWith.Obsidian), logseqDatabase = true)
        )
    }

    @Test
    fun `with nothing installed only another app is offered`() {
        assertEquals(listOf(OpenWith.DefaultApp), NotesAppChoice.offered(emptyList(), logseqDatabase = false))
    }

    @Test
    fun `every choice has a folder hint`() {
        OpenWith.entries.forEach { NotesAppChoice.folderHint(it) }
    }

    @Test
    fun `the editor is offered only when nothing opens Markdown`() {
        assertEquals(true, NotesAppChoice.shouldOfferEditor(emptyList(), anyEditor = false))
        assertEquals(false, NotesAppChoice.shouldOfferEditor(emptyList(), anyEditor = true))
        assertEquals(false, NotesAppChoice.shouldOfferEditor(listOf(OpenWith.Markor), anyEditor = false))
        assertEquals(false, NotesAppChoice.shouldOfferEditor(listOf(OpenWith.Obsidian), anyEditor = true))
    }

    @Test
    fun `a stored choice survives coming back and none is replaced by the suggestion`() {
        assertEquals(OpenWith.DefaultApp, NotesAppChoice.afterResume(true, OpenWith.DefaultApp, OpenWith.Markor))
        assertEquals(OpenWith.Markor, NotesAppChoice.afterResume(false, OpenWith.DefaultApp, OpenWith.Markor))
    }

    @Test
    fun `a stored choice the guide offers is shown`() {
        val offered = listOf(OpenWith.Markor, OpenWith.DefaultApp)
        assertEquals(OpenWith.DefaultApp, NotesAppChoice.shownChoice(OpenWith.DefaultApp, offered, OpenWith.Markor))
    }

    @Test
    fun `a stored choice the guide does not offer gives way to the suggestion`() {
        val offered = listOf(OpenWith.Markor, OpenWith.DefaultApp)
        assertEquals(OpenWith.Markor, NotesAppChoice.shownChoice(OpenWith.AskEveryTime, offered, OpenWith.Markor))
        assertEquals(OpenWith.Markor, NotesAppChoice.shownChoice(OpenWith.Obsidian, offered, OpenWith.Markor))
    }

    @Test
    fun `nothing stored shows the suggestion`() {
        assertEquals(OpenWith.Markor, NotesAppChoice.shownChoice(null, listOf(OpenWith.Markor, OpenWith.DefaultApp), OpenWith.Markor))
    }
}
