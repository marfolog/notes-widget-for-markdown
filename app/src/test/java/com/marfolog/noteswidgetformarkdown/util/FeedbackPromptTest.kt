package com.marfolog.noteswidgetformarkdown.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackPromptTest {

    private val now = 1_800_000_000_000L

    private fun due(
        answered: Boolean = false,
        guideDone: Boolean = true,
        visits: Int = 10,
        shows: Int = 0,
        canSend: Boolean = true
    ) = FeedbackPrompt.isDue(answered, guideDone, visits, shows, canSend)

    @Test
    fun `the tenth visit is the first one that makes it due`() {
        assertFalse(due(visits = 1))
        assertFalse(due(visits = 3))
        assertFalse(due(visits = 9))
        assertTrue(due(visits = 10))
        assertTrue(due(visits = 25))
    }

    @Test
    fun `never before the guide is finished`() {
        assertFalse(due(guideDone = false))
    }

    @Test
    fun `never again after any answer or the close button`() {
        assertFalse(due(answered = true))
        assertFalse(due(answered = true, visits = 99))
    }

    @Test
    fun `a banner nobody reacts to is shown on three visits and then never again`() {
        assertTrue(due(shows = 0))
        assertTrue(due(shows = 1))
        assertTrue(due(shows = 2))
        assertFalse(due(shows = 3))
        assertFalse(due(shows = 8, visits = 99))
    }

    @Test
    fun `an ignored banner is reported once, after its third showing`() {
        assertFalse(FeedbackPrompt.isIgnored(answered = false, bannerShows = 2, alreadyReported = false))
        assertTrue(FeedbackPrompt.isIgnored(answered = false, bannerShows = 3, alreadyReported = false))
        assertFalse(FeedbackPrompt.isIgnored(answered = false, bannerShows = 3, alreadyReported = true))
    }

    @Test
    fun `an answered banner is never reported as ignored`() {
        assertFalse(FeedbackPrompt.isIgnored(answered = true, bannerShows = 3, alreadyReported = false))
    }

    @Test
    fun `not asked on a day the form would refuse the answer`() {
        assertFalse(due(canSend = false))
        assertTrue(due(canSend = true))
    }

    @Test
    fun `the showings are counted`() {
        val store = InMemoryKeyValueStore()
        FeedbackPrompt.recordBannerShown(store)
        FeedbackPrompt.recordBannerShown(store)
        assertEquals(2, store.getInt("feedback_prompt_banner_shows"))
    }

    @Test
    fun `an answer ends the question`() {
        val store = InMemoryKeyValueStore()
        assertFalse(FeedbackPrompt.isAnswered(store))
        FeedbackPrompt.markAnswered(store)
        assertTrue(FeedbackPrompt.isAnswered(store))
        assertFalse(due(answered = FeedbackPrompt.isAnswered(store)))
    }

    @Test
    fun `only a sent form or the close button answers the question`() {
        assertTrue(FeedbackPrompt.endsQuestion(FeedbackPrompt.Exit.FormSent))
        assertTrue(FeedbackPrompt.endsQuestion(FeedbackPrompt.Exit.CloseButton))
        assertFalse(FeedbackPrompt.endsQuestion(FeedbackPrompt.Exit.ThumbThenFormClosed))
    }

    @Test
    fun `a thumb whose form was closed unsent leaves the banner its showings`() {
        val store = InMemoryKeyValueStore()
        FeedbackPrompt.recordBannerShown(store)
        // Thumb, then "Not now": nothing is marked, so the banner is due again under its normal schedule.
        assertFalse(FeedbackPrompt.isAnswered(store))
        assertTrue(due(answered = FeedbackPrompt.isAnswered(store), shows = store.getInt("feedback_prompt_banner_shows") ?: 0))
        // ...and still stops after its last showing.
        assertFalse(due(shows = FeedbackPrompt.MAX_BANNER_SHOWS))
    }

    @Test
    fun `a thumb is counted with the word the feedback form uses`() {
        assertEquals("up", FeedbackPrompt.answerOf(FeedbackThumbs.Up))
        assertEquals("down", FeedbackPrompt.answerOf(FeedbackThumbs.Down))
    }

    @Test
    fun `the visit counter counts fresh starts and survives a bad value`() {
        val store = InMemoryKeyValueStore()
        assertEquals(0, SettingsVisits.count(store))
        assertEquals(1, SettingsVisits.record(store))
        assertEquals(2, SettingsVisits.record(store))
        assertEquals(2, SettingsVisits.count(store))
        store.putInt("settings_visits", -7)
        assertEquals(1, SettingsVisits.record(store))
    }

    @Test
    fun `the events carry a fixed answer`() {
        assertEquals(listOf("answer" to "up"), UsageEvent.feedbackPrompt(UsageEvent.ANSWER_UP).toList())
        assertEquals("feedback_prompt", UsageEvent.FEEDBACK_PROMPT)
        assertEquals("feedback_prompt_shown", UsageEvent.FEEDBACK_PROMPT_SHOWN)
        assertEquals(
            listOf("up", "down", "dismissed", "ignored"),
            listOf(UsageEvent.ANSWER_UP, UsageEvent.ANSWER_DOWN, UsageEvent.ANSWER_DISMISSED, UsageEvent.ANSWER_IGNORED)
        )
    }

    @Test
    fun `event names stay within the 40 characters Firebase allows`() {
        listOf(UsageEvent.FEEDBACK_PROMPT, UsageEvent.FEEDBACK_PROMPT_SHOWN, UsageEvent.WIDGET_FOLDER_SET)
            .forEach { assertTrue(it, it.length <= 40) }
        assertEquals("widget_folder_set", UsageEvent.WIDGET_FOLDER_SET)
    }

    @Test
    fun `quick notes and folder events use fixed words`() {
        assertEquals(listOf("kind" to "existing"), UsageEvent.fastTargetSet(UsageEvent.TARGET_KIND_EXISTING).toList())
        assertEquals(listOf("kind" to "created"), UsageEvent.fastTargetSet(UsageEvent.TARGET_KIND_CREATED).toList())
        assertEquals(listOf("kind" to "cleared"), UsageEvent.fastTargetSet(UsageEvent.TARGET_KIND_CLEARED).toList())
        assertEquals(
            listOf("result" to "in_subfolders"),
            UsageEvent.folderSelected(com.marfolog.noteswidgetformarkdown.domain.model.FolderDiagnosis.NotesInSubfolders(1, emptyList(), false)).toList()
        )
    }
}
