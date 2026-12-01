package com.marfolog.noteswidgetformarkdown.util

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The app and `firestore.rules` are edited by hand, so this fails when one of them drifts from the other. */
class FeedbackRulesTest {

    private val rules: String = listOf(File("../firestore.rules"), File("firestore.rules"))
        .first { it.exists() }
        .readText()

    private fun quotedList(after: String): Set<String> =
        Regex("'([^']+)'").findAll(rules.substringAfter(after).substringBefore("]")).map { it.groupValues[1] }.toSet()

    @Test
    fun `every field the app sends is one the rules allow`() {
        val allowed = quotedList("function isFeedback(data) {\n      return data.keys().hasOnly([")
        val full = FeedbackPayload.of(
            FeedbackForm(thumbs = FeedbackThumbs.Up, text = "x", reasons = setOf(FeedbackReason.EasySetup)),
            "1.6.0",
            7
        ).keys + FeedbackPayload.FIELD_CREATED_AT

        assertEquals(full, allowed)
    }

    @Test
    fun `the field added later is optional in the rules`() {
        val required = quotedList("&& data.keys().hasAll([")

        assertEquals(setOf("appVersion", "versionCode", "createdAt", "thumbs", "text"), required)
        assertFalse(required.contains(FeedbackPayload.FIELD_REASONS))
    }

    @Test
    fun `the rules accept exactly the reason codes the app has`() {
        val allowed = quotedList("reasons.hasOnly([")

        assertEquals(FeedbackReason.entries.map { it.code }.toSet(), allowed)
        assertTrue(rules.contains("reasons.size() <= ${FeedbackReason.MAX_PER_FORM}"))
    }
}
