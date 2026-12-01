package com.marfolog.noteswidgetformarkdown.util

enum class FeedbackThumbs(val value: String) {
    Up("up"),
    Down("down");

    companion object {
        fun from(value: String?): FeedbackThumbs? = entries.firstOrNull { it.value == value }
    }
}

/**
 * A quick reason offered after a thumb is chosen. The [code] is what is stored and counted, so it
 * never changes and is never translated; the label lives in the string resources.
 */
enum class FeedbackReason(val code: String, val thumbs: FeedbackThumbs) {
    EasySetup("easy_setup", FeedbackThumbs.Up),
    LooksGood("looks_good", FeedbackThumbs.Up),
    OpensRight("opens_right", FeedbackThumbs.Up),
    QuickNotes("quick_notes", FeedbackThumbs.Up),
    WorksWithApp("works_with_app", FeedbackThumbs.Up),
    HardSetup("hard_setup", FeedbackThumbs.Down),
    NotesMissing("notes_missing", FeedbackThumbs.Down),
    OpensWrong("opens_wrong", FeedbackThumbs.Down),
    Layout("layout", FeedbackThumbs.Down),
    MissingFeature("missing_feature", FeedbackThumbs.Down);

    companion object {
        const val MAX_PER_FORM = 5

        fun from(code: String?): FeedbackReason? = entries.firstOrNull { it.code == code }

        fun forThumbs(thumbs: FeedbackThumbs): List<FeedbackReason> = entries.filter { it.thumbs == thumbs }
    }
}

/** Which hint the comment field shows, depending on what has been chosen so far. */
enum class FeedbackCommentHint { Default, Up, Down, MissingFeature }

/** What has been filled in the feedback dialog so far. Every part is optional. */
data class FeedbackForm(
    val thumbs: FeedbackThumbs? = null,
    val text: String = "",
    val reasons: Set<FeedbackReason> = emptySet()
) {

    /** A thumb alone says too little: it needs a reason or a few words with it. A text alone is fine. */
    val canSend: Boolean get() = orderedReasons.isNotEmpty() || text.isNotBlank()

    /** Reasons in the order they are offered, never more than the thumb has to offer. */
    val orderedReasons: List<FeedbackReason>
        get() = FeedbackReason.entries.filter { it in reasons && it.thumbs == thumbs }.take(FeedbackReason.MAX_PER_FORM)

    val commentHint: FeedbackCommentHint
        get() = when {
            FeedbackReason.MissingFeature in orderedReasons -> FeedbackCommentHint.MissingFeature
            thumbs == FeedbackThumbs.Up -> FeedbackCommentHint.Up
            thumbs == FeedbackThumbs.Down -> FeedbackCommentHint.Down
            else -> FeedbackCommentHint.Default
        }

    val trimmedText: String get() = capText(text.trim())

    /** Tapping the selected thumb again takes the answer back. Reasons of the other thumb go with it. */
    fun withThumbs(choice: FeedbackThumbs): FeedbackForm {
        val next = if (thumbs == choice) null else choice
        return copy(thumbs = next, reasons = reasons.filterTo(mutableSetOf()) { it.thumbs == next })
    }

    /** Tapping a chosen reason again takes it back; a reason of the other thumb is ignored. */
    fun withReason(reason: FeedbackReason): FeedbackForm = when {
        reason.thumbs != thumbs -> this
        reason in reasons -> copy(reasons = reasons - reason)
        else -> copy(reasons = reasons + reason)
    }

    fun withText(value: String): FeedbackForm = copy(text = capText(value))

    companion object {
        const val MAX_TEXT_LENGTH = 1000

        /** Cut to [MAX_TEXT_LENGTH] without leaving half of an emoji at the end. */
        fun capText(value: String): String {
            if (value.length <= MAX_TEXT_LENGTH) return value
            val end = if (Character.isHighSurrogate(value[MAX_TEXT_LENGTH - 1])) MAX_TEXT_LENGTH - 1 else MAX_TEXT_LENGTH
            return value.substring(0, end)
        }
    }
}
