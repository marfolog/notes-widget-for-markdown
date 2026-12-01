package com.marfolog.noteswidgetformarkdown.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FeedbackPayloadTest {

    @Test
    fun `a full answer becomes exactly the fields the rules allow, minus the server time`() {
        val form = FeedbackForm(
            thumbs = FeedbackThumbs.Up,
            text = "  Would love a pinned Groceries note.  "
        )

        assertEquals(
            mapOf(
                "appVersion" to "1.3.0",
                "versionCode" to 6,
                "thumbs" to "up",
                "text" to "Would love a pinned Groceries note."
            ),
            FeedbackPayload.of(form, versionName = "1.3.0", versionCode = 6)
        )
    }

    @Test
    fun `reasons are sent as their codes, in the order they are offered`() {
        val form = FeedbackForm(
            thumbs = FeedbackThumbs.Down,
            text = "More please",
            reasons = setOf(FeedbackReason.MissingFeature, FeedbackReason.HardSetup)
        )

        val payload = FeedbackPayload.of(form, "1.6.0", 7)

        assertEquals(listOf("hard_setup", "missing_feature"), payload["reasons"])
        assertEquals(setOf("appVersion", "versionCode", "thumbs", "text", "reasons"), payload.keys)
    }

    @Test
    fun `without reasons the document has exactly the old keys`() {
        val payload = FeedbackPayload.of(FeedbackForm(thumbs = FeedbackThumbs.Up, text = "Nice"), "1.6.0", 7)

        assertEquals(setOf("appVersion", "versionCode", "thumbs", "text"), payload.keys)
    }

    @Test
    fun `at most five reasons are sent`() {
        val form = FeedbackForm(thumbs = FeedbackThumbs.Up, reasons = FeedbackReason.entries.toSet())

        assertEquals(5, (FeedbackPayload.of(form, "1.6.0", 7)["reasons"] as List<*>).size)
    }

    @Test
    fun `reason codes are stable`() {
        assertEquals(
            listOf(
                "easy_setup", "looks_good", "opens_right", "quick_notes", "works_with_app",
                "hard_setup", "notes_missing", "opens_wrong", "layout", "missing_feature"
            ),
            FeedbackReason.entries.map { it.code }
        )
    }

    @Test
    fun `no thumb is sent as null`() {
        val payload = FeedbackPayload.of(FeedbackForm(text = "Works"), "1.3.0", 6)

        assertEquals(null, payload["thumbs"])
        assertEquals(setOf("appVersion", "versionCode", "thumbs", "text"), payload.keys)
    }

    @Test
    fun `text longer than the limit is cut to a thousand characters after trimming`() {
        val payload = FeedbackPayload.of(FeedbackForm(text = "   " + "x".repeat(1_500)), "1.3.0", 6)

        assertEquals("x".repeat(1_000), payload["text"])
    }

    @Test
    fun `only spaces become an empty text`() {
        val payload = FeedbackPayload.of(FeedbackForm(thumbs = FeedbackThumbs.Down, text = "  "), "1.3.0", 6)

        assertEquals("", payload["text"])
        assertEquals("down", payload["thumbs"])
    }
}
