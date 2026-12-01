package com.marfolog.noteswidgetformarkdown.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackFormTest {

    @Test
    fun `an empty form cannot be sent`() {
        assertFalse(FeedbackForm().canSend)
    }

    @Test
    fun `only spaces in the text box do not count as an answer`() {
        assertFalse(FeedbackForm(text = "   \n ").canSend)
    }

    @Test
    fun `a thumb alone is not enough to send`() {
        assertFalse(FeedbackForm(thumbs = FeedbackThumbs.Down).canSend)
        assertFalse(FeedbackForm(thumbs = FeedbackThumbs.Up, text = "  ").canSend)
    }

    @Test
    fun `a text alone, with or without a thumb, is enough to send`() {
        assertTrue(FeedbackForm(text = "Love it").canSend)
        assertTrue(FeedbackForm(thumbs = FeedbackThumbs.Up, text = "Love it").canSend)
    }

    @Test
    fun `a thumb with one reason is enough to send`() {
        val form = FeedbackForm().withThumbs(FeedbackThumbs.Down).withReason(FeedbackReason.Layout)

        assertTrue(form.canSend)
    }

    @Test
    fun `each thumb offers five reasons with the stable codes`() {
        assertEquals(
            listOf("easy_setup", "looks_good", "opens_right", "quick_notes", "works_with_app"),
            FeedbackReason.forThumbs(FeedbackThumbs.Up).map { it.code }
        )
        assertEquals(
            listOf("hard_setup", "notes_missing", "opens_wrong", "layout", "missing_feature"),
            FeedbackReason.forThumbs(FeedbackThumbs.Down).map { it.code }
        )
    }

    @Test
    fun `reasons are picked and taken back by tapping, and read back from their code`() {
        val picked = FeedbackForm(thumbs = FeedbackThumbs.Up)
            .withReason(FeedbackReason.LooksGood)
            .withReason(FeedbackReason.EasySetup)
        assertEquals(listOf(FeedbackReason.EasySetup, FeedbackReason.LooksGood), picked.orderedReasons)

        assertEquals(listOf(FeedbackReason.EasySetup), picked.withReason(FeedbackReason.LooksGood).orderedReasons)
        assertEquals(FeedbackReason.OpensWrong, FeedbackReason.from("opens_wrong"))
        assertNull(FeedbackReason.from("nope"))
    }

    @Test
    fun `a reason of the other thumb is ignored, and no reason is taken without a thumb`() {
        val up = FeedbackForm(thumbs = FeedbackThumbs.Up)
        assertTrue(up.withReason(FeedbackReason.HardSetup).reasons.isEmpty())
        assertTrue(FeedbackForm().withReason(FeedbackReason.EasySetup).reasons.isEmpty())
    }

    @Test
    fun `switching the thumb drops the reasons that no longer belong`() {
        val up = FeedbackForm(thumbs = FeedbackThumbs.Up, text = "keep me")
            .withReason(FeedbackReason.EasySetup)
            .withReason(FeedbackReason.QuickNotes)

        val down = up.withThumbs(FeedbackThumbs.Down)

        assertEquals(FeedbackThumbs.Down, down.thumbs)
        assertTrue(down.reasons.isEmpty())
        assertEquals("keep me", down.text)
    }

    @Test
    fun `taking the thumb back takes its reasons back too`() {
        val form = FeedbackForm(thumbs = FeedbackThumbs.Down).withReason(FeedbackReason.Layout)

        val cleared = form.withThumbs(FeedbackThumbs.Down)

        assertNull(cleared.thumbs)
        assertTrue(cleared.reasons.isEmpty())
    }

    @Test
    fun `reasons that do not match the thumb never count, even if they are in the set`() {
        val form = FeedbackForm(thumbs = FeedbackThumbs.Up, reasons = setOf(FeedbackReason.HardSetup))

        assertTrue(form.orderedReasons.isEmpty())
        assertFalse(form.canSend)
    }

    @Test
    fun `no more than five reasons are ever kept`() {
        val form = FeedbackForm(thumbs = FeedbackThumbs.Down, reasons = FeedbackReason.entries.toSet())

        assertEquals(5, form.orderedReasons.size)
        assertEquals(FeedbackReason.forThumbs(FeedbackThumbs.Down), form.orderedReasons)
    }

    @Test
    fun `the comment hint follows the thumb and a missing feature`() {
        assertEquals(FeedbackCommentHint.Default, FeedbackForm().commentHint)
        assertEquals(FeedbackCommentHint.Up, FeedbackForm(thumbs = FeedbackThumbs.Up).commentHint)
        assertEquals(FeedbackCommentHint.Down, FeedbackForm(thumbs = FeedbackThumbs.Down).commentHint)
        assertEquals(
            FeedbackCommentHint.MissingFeature,
            FeedbackForm(thumbs = FeedbackThumbs.Down).withReason(FeedbackReason.MissingFeature).commentHint
        )
    }

    @Test
    fun `thumbs are a single choice and tapping the chosen one again clears it`() {
        val up = FeedbackForm().withThumbs(FeedbackThumbs.Up)
        assertEquals(FeedbackThumbs.Up, up.thumbs)

        val switched = up.withThumbs(FeedbackThumbs.Down)
        assertEquals(FeedbackThumbs.Down, switched.thumbs)

        assertNull(switched.withThumbs(FeedbackThumbs.Down).thumbs)
    }

    @Test
    fun `typing stops at a thousand characters`() {
        val form = FeedbackForm().withText("a".repeat(1_200))

        assertEquals(1_000, form.text.length)
    }

    @Test
    fun `exactly a thousand characters are kept whole`() {
        val text = "b".repeat(1_000)

        assertEquals(text, FeedbackForm().withText(text).text)
    }

    @Test
    fun `the cut never leaves half an emoji behind`() {
        val text = "a".repeat(999) + "👍" + "tail"

        val capped = FeedbackForm.capText(text)

        assertEquals("a".repeat(999), capped)
    }

    @Test
    fun `the sent text is trimmed`() {
        assertEquals("More colours please", FeedbackForm(text = "  More colours please \n").trimmedText)
    }

    @Test
    fun `thumbs read back from their stored value`() {
        assertEquals(FeedbackThumbs.Up, FeedbackThumbs.from("up"))
        assertEquals(FeedbackThumbs.Down, FeedbackThumbs.from("down"))
        assertNull(FeedbackThumbs.from(null))
        assertNull(FeedbackThumbs.from("sideways"))
    }
}
