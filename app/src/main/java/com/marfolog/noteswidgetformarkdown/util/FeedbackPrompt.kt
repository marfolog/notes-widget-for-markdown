package com.marfolog.noteswidgetformarkdown.util

import android.content.Context
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.util.prompt.PROMPTS
import com.marfolog.noteswidgetformarkdown.util.prompt.PromptIds
import com.marfolog.noteswidgetformarkdown.util.prompt.PromptSurfaces

/**
 * The one-tap question at the top of settings, "How is the widget working for you?". A thumb opens
 * the feedback form with that thumb already chosen, so the text stays optional; sending is the form's
 * own business, with its once-a-day limit. A sent form or the close button ends the question for
 * good; a thumb whose form was closed unsent does not, or one stray tap and "Not now" would have
 * silenced the question for everyone who meant to answer later.
 *
 * Only the Play build lists the prompt (see `FlavorPrompts`): there the answer is counted. The foss
 * build has no network and keeps the "Send feedback" row it always had.
 */
object FeedbackPrompt {

    const val MIN_VISITS = 10

    /** A banner nobody reacts to is shown on this many visits and then never again. */
    const val MAX_BANNER_SHOWS = 3

    private const val KEY_ANSWERED = "feedback_prompt_answered"
    private const val KEY_BANNER_SHOWS = "feedback_prompt_banner_shows"
    private const val KEY_IGNORED_LOGGED = "feedback_prompt_ignored_logged"

    /**
     * Whether the banner has earned its place: the guide is done, settings were opened [MIN_VISITS]
     * times, it has not been shown [MAX_BANNER_SHOWS] times without a reaction, and the form could
     * actually be sent today ([canSend], the form's once-a-day rule): a thumb that leads to "come
     * back tomorrow" is worse than no question. Where and when it may appear next to other prompts
     * is decided by the prompt coordinator.
     */
    fun isDue(answered: Boolean, guideDone: Boolean, visits: Int, bannerShows: Int = 0, canSend: Boolean = true): Boolean =
        !answered && guideDone && canSend && visits >= MIN_VISITS && bannerShows < MAX_BANNER_SHOWS

    /**
     * The banner was shown as often as it will be and nobody answered or closed it: that is an answer
     * of its own, counted once, so a question nobody reacted to can be told from one nobody saw.
     */
    internal fun isIgnored(answered: Boolean, bannerShows: Int, alreadyReported: Boolean): Boolean =
        !answered && !alreadyReported && bannerShows >= MAX_BANNER_SHOWS

    /** The ways the banner's question can end, for [endsQuestion]. */
    enum class Exit { FormSent, CloseButton, ThumbThenFormClosed }

    /** Whether [exit] is an answer: only a sent form and the close button are, a form left unsent is not. */
    internal fun endsQuestion(exit: Exit): Boolean = when (exit) {
        Exit.FormSent, Exit.CloseButton -> true
        Exit.ThumbThenFormClosed -> false
    }

    /** The value counted for a thumb: the same word the feedback form uses for it. */
    internal fun answerOf(thumbs: FeedbackThumbs): String = thumbs.value

    /** Whether this build asks at all: only the one that lists the prompt does. */
    val isAskedHere: Boolean get() = PROMPTS.any { it.id == PromptIds.FEEDBACK_BANNER }

    fun isAnswered(context: Context): Boolean = isAnswered(store(context))

    internal fun isAnswered(store: KeyValueStore): Boolean = store.getBoolean(KEY_ANSWERED, false)

    /** Records [answer] for [exit] when that exit is an answer, and does nothing when it is not. */
    fun answerBy(context: Context, exit: Exit, answer: String) {
        if (endsQuestion(exit)) answer(context, answer)
    }

    /** Records the answer for good and counts it. */
    fun answer(context: Context, answer: String) {
        markAnswered(store(context))
        PromptSurfaces.answered(context, PromptIds.FEEDBACK_BANNER)
        Telemetry.event(UsageEvent.FEEDBACK_PROMPT, *UsageEvent.feedbackPrompt(answer))
    }

    internal fun markAnswered(store: KeyValueStore) = store.putBoolean(KEY_ANSWERED, true)

    fun bannerShows(context: Context): Int = (store(context).getInt(KEY_BANNER_SHOWS) ?: 0).coerceAtLeast(0)

    internal fun recordBannerShown(store: KeyValueStore) =
        store.putInt(KEY_BANNER_SHOWS, (store.getInt(KEY_BANNER_SHOWS) ?: 0) + 1)

    /** Counted when the banner is put on screen, once per visit. */
    fun recordBannerShown(context: Context) = recordBannerShown(store(context))

    /** After the last showing, the first visit that finds the banner still unanswered reports it once. */
    fun reportIgnoredOnce(context: Context) {
        val store = store(context)
        val reported = store.getBoolean(KEY_IGNORED_LOGGED, false)
        if (!isIgnored(isAnswered(store), bannerShows(context), reported)) return
        store.putBoolean(KEY_IGNORED_LOGGED, true)
        Telemetry.event(UsageEvent.FEEDBACK_PROMPT, *UsageEvent.feedbackPrompt(UsageEvent.ANSWER_IGNORED))
    }

    fun reportShown() {
        Telemetry.event(UsageEvent.FEEDBACK_PROMPT_SHOWN)
    }

    private fun store(context: Context): KeyValueStore = SharedPreferencesStore(
        context.getSharedPreferences(SetupActivity.PREFS_NAME, Context.MODE_PRIVATE)
    )
}
