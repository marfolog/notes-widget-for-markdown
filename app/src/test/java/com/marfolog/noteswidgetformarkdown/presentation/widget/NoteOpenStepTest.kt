package com.marfolog.noteswidgetformarkdown.presentation.widget

import com.marfolog.noteswidgetformarkdown.domain.model.NoteSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteOpenStepTest {

    private fun note(isExtra: Boolean = false, folder: String = "Notes") = NoteSummary(
        id = "welcome",
        fileName = "Welcome to Notes Widget.md",
        title = "Welcome to Notes Widget",
        preview = "",
        lastModified = 0L,
        fileUri = "content://com.android.externalstorage.documents/document/primary%3ADocuments%2F$folder%2FWelcome.md",
        isExtra = isExtra
    )

    @Test
    fun `the default setting tries Obsidian's link first`() {
        assertEquals(OpenStep.ObsidianLink, openStepFor(OpenWith.Obsidian, note(), noteFolderPath = null))
    }

    @Test
    fun `an extra note outside any vault goes to the file even with Obsidian chosen`() {
        assertEquals(OpenStep.File, openStepFor(OpenWith.Obsidian, note(isExtra = true), noteFolderPath = null))
    }

    @Test
    fun `the other settings open the file, or ask every time`() {
        assertEquals(OpenStep.File, openStepFor(OpenWith.DefaultApp, note(), "Notes"))
        assertEquals(OpenStep.FileChooser, openStepFor(OpenWith.AskEveryTime, note(), "Notes"))
    }

    @Test
    fun `without Obsidian on the phone the file itself is tried next`() {
        assertEquals(OpenStep.File, nextOpenStep(OpenStep.ObsidianLink))
    }

    @Test
    fun `when no app takes the file either nothing is left and the user is told`() {
        assertNull(nextOpenStep(OpenStep.File))
        assertNull(nextOpenStep(OpenStep.FileChooser))
    }

    @Test
    fun `Markor gets the file itself`() {
        assertEquals(OpenStep.MarkorFile, openStepFor(OpenWith.Markor, note(), "Notes"))
    }

    @Test
    fun `Logseq gets a link for a note in journals or pages`() {
        assertEquals(OpenStep.LogseqLink, openStepFor(OpenWith.Logseq, note(folder = "Logseq%2Fjournals"), null))
        assertEquals(OpenStep.LogseqLink, openStepFor(OpenWith.Logseq, note(folder = "Logseq%2Fpages"), null))
    }

    @Test
    fun `Logseq gets the file for a note outside journals and pages`() {
        assertEquals(OpenStep.File, openStepFor(OpenWith.Logseq, note(folder = "Logseq%2Fassets"), null))
        assertEquals(OpenStep.File, openStepFor(OpenWith.Logseq, note(), null))
    }

    @Test
    fun `a note whose uri has no document id has no Logseq place`() {
        assertNull(logseqPlaceOf(note().copy(fileUri = "content://x/tree/y")))
    }

    @Test
    fun `without Logseq or Markor the file itself is tried next`() {
        assertEquals(OpenStep.File, nextOpenStep(OpenStep.LogseqLink))
        assertEquals(OpenStep.File, nextOpenStep(OpenStep.MarkorFile))
    }

    @Test
    fun `every setting names the app it opens notes in`() {
        assertEquals("md.obsidian", packageOf(OpenWith.Obsidian))
        assertEquals("net.gsantner.markor", packageOf(OpenWith.Markor))
        assertEquals("com.logseq.app", packageOf(OpenWith.Logseq))
        assertNull(packageOf(OpenWith.DefaultApp))
        assertNull(packageOf(OpenWith.AskEveryTime))
    }

    @Test
    fun `the setting is read back from its stored word and falls back to Obsidian`() {
        OpenWith.entries.forEach { assertEquals(it, OpenWith.from(it.storageValue)) }
        assertEquals(OpenWith.Obsidian, OpenWith.from(null))
        assertEquals(OpenWith.Obsidian, OpenWith.from("unknown"))
    }

    @Test
    fun `Logseq 2 gets the file instead of a link it cannot open`() {
        val inJournals = note(folder = "Logseq%2Fjournals")
        assertEquals(OpenStep.LogseqLink, openStepFor(OpenWith.Logseq, inJournals, null, logseqUsable = true))
        assertEquals(OpenStep.File, openStepFor(OpenWith.Logseq, inJournals, null, logseqUsable = false))
    }

    @Test
    fun `Logseq being unusable changes nothing for other apps`() {
        assertEquals(OpenStep.MarkorFile, openStepFor(OpenWith.Markor, note(), "Notes", logseqUsable = false))
        assertEquals(OpenStep.ObsidianLink, openStepFor(OpenWith.Obsidian, note(), "Notes", logseqUsable = false))
    }
}
