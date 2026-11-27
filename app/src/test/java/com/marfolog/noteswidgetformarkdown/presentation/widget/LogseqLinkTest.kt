package com.marfolog.noteswidgetformarkdown.presentation.widget

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogseqLinkTest {

    private val journals = LogseqLink.Kind.Journals
    private val pages = LogseqLink.Kind.Pages

    @Test
    fun `an encoded document uri gives the decoded id`() {
        assertEquals(
            "primary:Documents/Logseq/pages/a.md",
            LogseqLink.documentIdOf("content://com.android.externalstorage.documents/document/primary%3ADocuments%2FLogseq%2Fpages%2Fa.md")
        )
    }

    @Test
    fun `a tree plus document uri gives the document part`() {
        assertEquals(
            "primary:Documents/Logseq/journals/2026_11_11.md",
            LogseqLink.documentIdOf(
                "content://com.android.externalstorage.documents/tree/primary%3ADocuments%2FLogseq/document/primary%3ADocuments%2FLogseq%2Fjournals%2F2026_11_11.md"
            )
        )
    }

    @Test
    fun `a uri without a document or with an empty one gives null`() {
        assertNull(LogseqLink.documentIdOf("content://com.android.externalstorage.documents/tree/primary%3ADocuments"))
        assertNull(LogseqLink.documentIdOf("content://x/document/"))
    }

    @Test
    fun `journals and pages folders are found with their graph`() {
        assertEquals(LogseqLink.Place("Logseq", journals), LogseqLink.placeOfFolder("primary:Documents/Logseq/journals"))
        assertEquals(LogseqLink.Place("Logseq", pages), LogseqLink.placeOfFolder("primary:Documents/Logseq/pages"))
    }

    @Test
    fun `a nested graph path uses the folder directly above`() {
        assertEquals(LogseqLink.Place("graph", pages), LogseqLink.placeOfFolder("primary:A/B/C/graph/pages"))
    }

    @Test
    fun `a trailing slash is ignored`() {
        assertEquals(LogseqLink.Place("Logseq", journals), LogseqLink.placeOfFolder("primary:Logseq/journals/"))
    }

    @Test
    fun `an id without a colon is read as a path`() {
        assertEquals(LogseqLink.Place("g", pages), LogseqLink.placeOfFolder("g/pages"))
    }

    @Test
    fun `a folder with no graph above it gives null`() {
        assertNull(LogseqLink.placeOfFolder("primary:journals"))
        assertNull(LogseqLink.placeOfFolder("primary:"))
        assertNull(LogseqLink.placeOfFolder(""))
    }

    @Test
    fun `any other folder gives null`() {
        assertNull(LogseqLink.placeOfFolder("primary:Documents/Logseq/assets"))
        assertNull(LogseqLink.placeOfFolder("primary:Documents/Logseq"))
    }

    @Test
    fun `a file is placed by its folder`() {
        assertEquals(LogseqLink.Place("Logseq", journals), LogseqLink.placeOfFile("primary:Documents/Logseq/journals/2026_11_11.md"))
        assertEquals(LogseqLink.Place("Logseq", pages), LogseqLink.placeOfFile("primary:Documents/Logseq/pages/a.md"))
        assertNull(LogseqLink.placeOfFile("primary:Documents/Logseq/other/a.md"))
        assertNull(LogseqLink.placeOfFile("a.md"))
    }

    @Test
    fun `a journal file is titled by Logseq's default date format`() {
        assertEquals("Nov 11th, 2026", LogseqLink.pageTitle("2026_11_11.md", journals))
    }

    @Test
    fun `the markdown extension is dropped either way`() {
        assertEquals("Nov 11th, 2026", LogseqLink.pageTitle("2026_11_11.markdown", journals))
        assertEquals("a", LogseqLink.pageTitle("a.markdown", pages))
    }

    @Test
    fun `day ordinals follow English rules`() {
        val expected = mapOf(
            1 to "1st", 2 to "2nd", 3 to "3rd", 4 to "4th", 11 to "11th", 12 to "12th", 13 to "13th",
            21 to "21st", 22 to "22nd", 23 to "23rd", 31 to "31st", 10 to "10th", 20 to "20th"
        )
        expected.forEach { (day, ordinal) ->
            assertEquals("Jan $ordinal, 2026", LogseqLink.journalTitle(LocalDate.of(2026, 1, day)))
        }
    }

    @Test
    fun `a journal not named by a date keeps its name`() {
        assertEquals("notes", LogseqLink.pageTitle("notes.md", journals))
        assertEquals("2026_13_45", LogseqLink.pageTitle("2026_13_45.md", journals))
    }

    @Test
    fun `a journal date parses or gives null`() {
        assertEquals(LocalDate.of(2026, 11, 11), LogseqLink.journalDate("2026_11_11"))
        assertNull(LogseqLink.journalDate("nope"))
    }

    @Test
    fun `a page file is its title with triple underscores as slashes`() {
        assertEquals("Projects/Alpha", LogseqLink.pageTitle("Projects___Alpha.md", pages))
    }

    @Test
    fun `a page title is percent decoded including multibyte characters`() {
        assertEquals("a b?", LogseqLink.pageTitle("a%20b%3F.md", pages))
        assertEquals("Café", LogseqLink.pageTitle("Caf%C3%A9.md", pages))
    }

    @Test
    fun `a literal plus stays a plus`() {
        assertEquals("C++ notes", LogseqLink.pageTitle("C++ notes.md", pages))
        assertEquals("a+b c", LogseqLink.percentDecode("a+b%20c"))
    }

    @Test
    fun `a sign after the percent is not a hex digit`() {
        assertEquals("%+1", LogseqLink.percentDecode("%+1"))
        assertEquals("%-1", LogseqLink.percentDecode("%-1"))
        assertEquals("%1+", LogseqLink.percentDecode("%1+"))
        assertEquals("%+1 A", LogseqLink.percentDecode("%+1%20%41"))
    }

    @Test
    fun `upper and lower case hex both decode`() {
        assertEquals("\u00e9\u00e9", LogseqLink.percentDecode("%C3%A9%c3%a9"))
    }

    @Test
    fun `a stray percent is kept`() {
        assertEquals("100%", LogseqLink.percentDecode("100%"))
        assertEquals("50%zz", LogseqLink.percentDecode("50%zz"))
        assertEquals("%4", LogseqLink.percentDecode("%4"))
        assertEquals("plain", LogseqLink.percentDecode("plain"))
    }

    @Test
    fun `non ascii text without escapes survives decoding`() {
        assertEquals("Café 100%", LogseqLink.percentDecode("Café 100%"))
    }

    @Test
    fun `the deep link encodes spaces as percent twenty`() {
        assertEquals("logseq://graph/My%20Graph?page=Nov%2011th%2C%202026", LogseqLink.deepLink("My Graph", "Nov 11th, 2026"))
    }

    @Test
    fun `the deep link encodes slashes and unicode`() {
        assertEquals("logseq://graph/g?page=Projects%2FAlpha", LogseqLink.deepLink("g", "Projects/Alpha"))
        assertEquals("logseq://graph/g?page=Caf%C3%A9", LogseqLink.deepLink("g", "Café"))
    }

    @Test
    fun `a literal plus in a deep link is encoded`() {
        assertEquals("logseq://graph/g?page=C%2B%2B", LogseqLink.deepLink("g", "C++"))
    }

    @Test
    fun `only major version two or later is the database version`() {
        assertTrue(LogseqLink.isDatabaseVersion("2.0.2"))
        assertTrue(LogseqLink.isDatabaseVersion("10.1"))
        assertFalse(LogseqLink.isDatabaseVersion("0.10.15"))
        assertFalse(LogseqLink.isDatabaseVersion("1.0.0"))
    }

    @Test
    fun `an unknown version is not taken for the database version`() {
        assertFalse(LogseqLink.isDatabaseVersion(null))
        assertFalse(LogseqLink.isDatabaseVersion(""))
        assertFalse(LogseqLink.isDatabaseVersion("abc"))
    }
}
