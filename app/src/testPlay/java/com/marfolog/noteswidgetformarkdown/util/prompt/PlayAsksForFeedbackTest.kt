package com.marfolog.noteswidgetformarkdown.util.prompt

import com.marfolog.noteswidgetformarkdown.util.FeedbackPrompt
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Play build counts the answer through the analytics, so it is the one that asks. */
class PlayAsksForFeedbackTest {

    @Test
    fun `the registry of the play build has the feedback banner`() {
        assertTrue(PROMPTS.any { it.id == PromptIds.FEEDBACK_BANNER })
        assertTrue(FeedbackPrompt.isAskedHere)
    }
}
