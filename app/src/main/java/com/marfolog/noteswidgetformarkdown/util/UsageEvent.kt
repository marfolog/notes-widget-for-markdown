package com.marfolog.noteswidgetformarkdown.util

import com.marfolog.noteswidgetformarkdown.domain.model.FolderDiagnosis
import com.marfolog.noteswidgetformarkdown.presentation.widget.WidgetBackground

/**
 * Every name and value [Telemetry] may send. Values come only from the fixed sets below or from
 * enums the app defines itself — never from a note, a file name or a folder.
 *
 * Firebase caps event and parameter names at 40 characters, user property names at 24 and their
 * values at 36.
 */
object UsageEvent {

    const val SETUP_STEP_DONE = "setup_step_done"
    const val SETUP_SKIPPED = "setup_skipped"

    const val WIDGET_ADDED = "widget_added"
    const val NOTE_OPENED = "note_opened"
    const val NOTE_CREATED = "note_created"
    const val NOTE_HANDED_TO_APP = "note_handed_to_app"
    const val FAST_NOTE_SAVED = "fast_note_saved"
    const val REFRESH_TAPPED = "refresh_tapped"
    const val SETTINGS_OPENED = "settings_opened"

    const val FOLDER_SELECTED = "folder_selected"
    const val EXTRA_FILE_ADDED = "extra_file_added"
    const val EXTRA_FILE_REMOVED = "extra_file_removed"
    const val FAST_TARGET_SET = "fast_target_set"
    const val WIDGET_FOLDER_SET = "widget_folder_set"
    const val VAULT_ROOT_SET = "vault_root_set"
    const val GIT_ROOT_SET = "git_root_set"
    const val CARD_COLOR_CHANGED = "card_color_changed"
    const val CARD_REORDERED = "card_reordered"
    const val CARD_HEIGHT_CHANGED = "card_height_changed"
    const val SETTING_CHANGED = "setting_changed"
    const val ABOUT_CLICKED = "about_clicked"
    const val LANGUAGE_OPENED = "language_opened"

    const val RATE_CHIP_SHOWN = "rate_chip_shown"
    const val RATE_CHIP_TAPPED = "rate_chip_tapped"
    const val RATE_DIALOG_SHOWN = "rate_dialog_shown"
    const val RATE_NATIVE_REQUESTED = "rate_native_requested"
    const val RATE_NATIVE_FINISHED = "rate_native_finished"
    const val RATE_DIALOG_CHOICE = "rate_dialog_choice"

    const val FEEDBACK_DIALOG_SHOWN = "feedback_dialog_shown"
    const val FEEDBACK_DIALOG_CHOICE = "feedback_dialog_choice"
    const val FEEDBACK_THUMBS = "feedback_thumbs"
    const val FEEDBACK_REASONS = "feedback_reasons"

    const val FEEDBACK_PROMPT_SHOWN = "feedback_prompt_shown"
    const val FEEDBACK_PROMPT = "feedback_prompt"

    const val FOLDER_PICKER_OPENED = "folder_picker_opened"
    const val FOLDER_PICKER_CLOSED = "folder_picker_closed"
    const val STARTER_OFFER_TAPPED = "starter_offer_tapped"
    const val STARTER_FOLDER = "starter_folder"
    const val GET_EDITOR_TAPPED = "get_editor_tapped"

    const val SYNC_PROBLEM_SHOWN = "sync_problem_shown"

    const val WHATS_NEW_SHOWN = "whats_new_shown"
    const val WHATS_NEW_CHOICE = "whats_new_choice"

    const val PARAM_STEP = "step"
    const val PARAM_TYPE = "type"
    const val PARAM_TARGET = "target"
    const val PARAM_STYLE = "style"
    const val PARAM_FROM = "from"
    const val PARAM_SETTING = "setting"
    const val PARAM_VALUE = "value"
    const val PARAM_BUTTON = "button"
    const val PARAM_WINDOW = "window"
    const val PARAM_CHOICE = "choice"
    const val PARAM_VERSION = "version"
    const val PARAM_DURATION = "duration"
    const val PARAM_RESULT = "result"
    const val PARAM_KIND = "kind"
    const val PARAM_ANSWER = "answer"

    const val PICKER_KIND_PICK = "pick"
    const val PICKER_KIND_SUBFOLDER = "subfolder"
    const val PICKER_KIND_STARTER = "starter"
    const val PICKER_RESULT_PICKED = "picked"
    const val PICKER_RESULT_CANCELLED = "cancelled"

    const val STARTER_CREATED = "created"
    const val STARTER_EXISTING = "existing"
    const val STARTER_FAILED = "failed"

    /** `duration` of `rate_native_finished` when no card was shown, next to the buckets of [nativeDuration]. */
    const val DURATION_TIMEOUT = "timeout"
    const val DURATION_ERROR = "error"
    const val DURATION_GONE = "gone"

    const val TARGET_LOGSEQ = "logseq"

    const val TARGET_KIND_EXISTING = "existing"
    const val TARGET_KIND_CREATED = "created"
    const val TARGET_KIND_CLEARED = "cleared"

    const val ANSWER_UP = "up"
    const val ANSWER_DOWN = "down"
    const val ANSWER_DISMISSED = "dismissed"
    const val ANSWER_IGNORED = "ignored"

    const val STEP_CONSENT = "consent"
    const val STEP_FOLDER = "folder"
    const val STEP_BUTTONS = "buttons"
    const val STEP_WIDGET = "widget"
    const val STEP_FINISHED = "finished"

    const val SYNC_PROBLEM_CANT_CONNECT = "cant_connect"
    const val SYNC_PROBLEM_NOT_PUSHED = "not_pushed"
    const val SYNC_PROBLEM_STUCK = "stuck"
    const val SYNC_PROBLEM_STALE = "stale"

    const val WHATS_NEW_STEP_BUTTONS = "buttons"
    const val WHATS_NEW_STEP_NEWS = "news"

    const val WIDGET_CARDS = "cards"
    const val WIDGET_LIST = "list"
    const val WIDGET_BOTH = "both"
    const val WIDGET_NONE = "none"

    const val FROM_WIDGET = "widget"
    const val FROM_LAUNCHER = "launcher"
    const val FROM_SYNC_CHIP = "sync_chip"
    const val FROM_FAST_NOTE_ERROR = "fast_note_error"
    const val FROM_RATE_CHIP = "rate_chip"
    const val FROM_AFTER_FAST_NOTE = "after_fast_note"
    const val FROM_AFTER_NEW_NOTE = "after_new_note"
    const val FROM_ONBOARDING = "onboarding"
    const val FROM_WHATS_NEW = "whats_new"
    const val FROM_SETTINGS = "settings"

    const val SETTING_OPEN_WITH = "open_with"
    const val SETTING_SYNC_MODE = "sync_mode"
    const val SETTING_STALE_HOURS = "stale_hours"
    const val SETTING_THEME = "theme"
    const val SETTING_TELEMETRY = "telemetry"
    const val SETTING_RATE_CHIP = "rate_chip"
    const val SETTING_FAST_NOTE_STYLE = "fast_note_style"
    const val SETTING_WIDGET_BACKGROUND = "widget_background"
    const val SETTING_WIDGET_COLOR = "widget_color"
    const val SETTING_ADD_BUTTONS = "add_buttons"
    const val SETTING_DEFAULT_CARD_SIZE = "default_card_size"
    const val SETTING_DEFAULT_CARD_TEXT_SIZE = "default_card_text_size"
    const val SETTING_DEFAULT_CARD_COLOR = "default_card_color"

    const val BUTTON_REPORT_BUG = "report_bug"
    const val BUTTON_RATE = "rate"
    const val BUTTON_SAY_HI = "say_hi"
    const val BUTTON_SOURCE = "source"
    const val BUTTON_FEEDBACK = "feedback"
    const val BUTTON_PRIVACY = "privacy"

    const val CHOICE_RATE = "rate"
    const val CHOICE_IDEA = "idea"
    const val CHOICE_LATER = "later"
    const val CHOICE_NEVER = "never"
    const val CHOICE_SENT = "sent"
    const val CHOICE_DISMISSED = "dismissed"

    const val PROPERTY_WIDGET_TYPE = "widget_type"
    const val PROPERTY_SYNC_MODE = "sync_mode"
    const val PROPERTY_OPEN_WITH = "open_with"
    const val PROPERTY_HAS_EXTRA_NOTES = "has_extra_notes"
    const val PROPERTY_FAST_NOTE_STYLE = "fast_note_style"
    const val PROPERTY_WIDGET_ALPHA = "widget_alpha"
    const val PROPERTY_WIDGET_COLOR = "widget_color"

    private val KNOWN_OPENED_FROM = setOf(FROM_WIDGET, FROM_SYNC_CHIP, FROM_FAST_NOTE_ERROR)

    /**
     * How long Google's rating card took, in three buckets: Google does not say whether it was shown,
     * but one that was not ends at once and one someone interacted with takes seconds.
     */
    fun nativeDuration(millis: Long): String = when {
        millis < 1_000 -> "lt1s"
        millis <= 5_000 -> "1to5s"
        else -> "gt5s"
    }

    fun onOff(enabled: Boolean): String = if (enabled) "on" else "off"

    /** The notes app choice, same shape as [addButtonsChanged]; [value] is an [OpenWith] storage value. */
    fun notesAppChosen(value: String, from: String): Array<Pair<String, String>> = arrayOf(
        PARAM_SETTING to SETTING_OPEN_WITH,
        PARAM_VALUE to value,
        PARAM_FROM to from
    )

    /**
     * The add buttons choice as the parameters of [SETTING_CHANGED]: one setting, told apart by
     * where it was changed ([FROM_ONBOARDING], [FROM_WHATS_NEW] or [FROM_SETTINGS]).
     */
    fun addButtonsChanged(shown: Boolean, from: String): Array<Pair<String, String>> = arrayOf(
        PARAM_SETTING to SETTING_ADD_BUTTONS,
        PARAM_VALUE to onOff(shown),
        PARAM_FROM to from
    )

    /** `folder_selected`: what the new folder turned out to hold, as one of a few fixed words. */
    fun folderSelected(diagnosis: FolderDiagnosis): Array<Pair<String, String>> =
        arrayOf(PARAM_RESULT to diagnosis.eventValue)

    /** `folder_picker_opened`: [kind] is one of the `PICKER_KIND_*` values, [from] where the picker was opened. */
    fun folderPickerOpened(kind: String, from: String): Array<Pair<String, String>> =
        arrayOf(PARAM_KIND to kind, PARAM_FROM to from)

    /** `folder_picker_closed`: the same two as when it opened, and whether a folder came back. */
    fun folderPickerClosed(kind: String, from: String, picked: Boolean): Array<Pair<String, String>> = arrayOf(
        PARAM_KIND to kind,
        PARAM_FROM to from,
        PARAM_RESULT to if (picked) PICKER_RESULT_PICKED else PICKER_RESULT_CANCELLED
    )

    /** `starter_folder`: [result] is one of the `STARTER_*` values. */
    fun starterFolder(result: String): Array<Pair<String, String>> = arrayOf(PARAM_RESULT to result)

    /**
     * Why Google's card did not run, for `duration` of `rate_native_finished`: Play answering with an
     * error is told apart from Play not answering within the wait.
     */
    fun nativeUnavailable(requestFinished: Boolean): String = if (requestFinished) DURATION_ERROR else DURATION_TIMEOUT

    /** `fast_target_set`: [kind] is one of the `TARGET_KIND_*` values. */
    fun fastTargetSet(kind: String): Array<Pair<String, String>> = arrayOf(PARAM_KIND to kind)

    /** `feedback_prompt`: [answer] is one of `ANSWER_UP`, `ANSWER_DOWN`, `ANSWER_DISMISSED` or `ANSWER_IGNORED`. */
    fun feedbackPrompt(answer: String): Array<Pair<String, String>> = arrayOf(PARAM_ANSWER to answer)

    fun yesNo(value: Boolean): String = if (value) "yes" else "no"

    fun widgetType(cardWidgets: Int, listWidgets: Int): String = when {
        cardWidgets > 0 && listWidgets > 0 -> WIDGET_BOTH
        cardWidgets > 0 -> WIDGET_CARDS
        listWidgets > 0 -> WIDGET_LIST
        else -> WIDGET_NONE
    }

    /** Widget background opacity in four buckets, so the property says how, not exactly how much. */
    fun widgetAlpha(percent: Int): String = when (WidgetBackground.snap(percent)) {
        100 -> "100"
        in 75..95 -> "75-95"
        in 30..70 -> "30-70"
        else -> "0-25"
    }

    /**
     * What a submitted feedback form is counted as: the choice, the thumb and the fixed reason
     * codes (at most 59 characters joined, under the 100 of an event parameter). The text never
     * leaves through here.
     */
    fun feedbackSent(form: FeedbackForm): List<Pair<String, Pair<String, String>>> =
        listOf(FEEDBACK_DIALOG_CHOICE to (PARAM_CHOICE to CHOICE_SENT)) +
            listOfNotNull(
                form.thumbs?.let { FEEDBACK_THUMBS to (PARAM_VALUE to it.value) },
                form.orderedReasons.takeIf { it.isNotEmpty() }
                    ?.let { FEEDBACK_REASONS to (PARAM_VALUE to it.joinToString(",") { reason -> reason.code }) }
            )

    /** No extra means the launcher; anything unknown is folded into it rather than sent as is. */
    fun openedFrom(extra: String?): String = extra?.takeIf { it in KNOWN_OPENED_FROM } ?: FROM_LAUNCHER
}
