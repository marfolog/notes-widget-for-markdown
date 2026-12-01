package com.marfolog.noteswidgetformarkdown.util.prompt

import com.marfolog.noteswidgetformarkdown.util.FeedbackPrompt
import com.marfolog.noteswidgetformarkdown.util.InMemoryKeyValueStore
import java.time.ZoneOffset
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/** The foss build counts no answer, so it has no banner: nowhere, however often settings are opened. */
class FossNeverAsksForFeedbackTest {

    @Test
    fun `the registry of the foss build has no feedback banner`() {
        assertFalse(PROMPTS.any { it.id == PromptIds.FEEDBACK_BANNER })
        assertFalse(FeedbackPrompt.isAskedHere)
    }

    @Test
    fun `settings opened many times with everything done show nothing in the foss build`() {
        val history = PromptHistory(InMemoryKeyValueStore(), ZoneOffset.UTC)
        val facts = PromptFacts(guideDone = true, setupComplete = true, settingsVisits = 50)
        val chosen = PromptCoordinator.decide(PROMPTS, PromptContext(1_760_000_000_000L, Surface.Settings, facts, history))
        assertNull(chosen)
    }
}
