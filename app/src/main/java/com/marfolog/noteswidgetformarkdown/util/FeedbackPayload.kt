package com.marfolog.noteswidgetformarkdown.util

/**
 * The one document the Play build sends when feedback is submitted. Field names match
 * `firestore.rules` in the repository root; the server adds the time itself.
 */
internal object FeedbackPayload {

    const val FIELD_APP_VERSION = "appVersion"
    const val FIELD_VERSION_CODE = "versionCode"
    const val FIELD_CREATED_AT = "createdAt"
    const val FIELD_THUMBS = "thumbs"
    const val FIELD_TEXT = "text"
    const val FIELD_REASONS = "reasons"

    /** `reasons` is left out when nothing was picked, so that document looks the same as before it existed. */
    fun of(form: FeedbackForm, versionName: String, versionCode: Int): Map<String, Any?> = buildMap {
        put(FIELD_APP_VERSION, versionName)
        put(FIELD_VERSION_CODE, versionCode)
        put(FIELD_THUMBS, form.thumbs?.value)
        put(FIELD_TEXT, form.trimmedText)
        val reasons = form.orderedReasons.map { it.code }
        if (reasons.isNotEmpty()) put(FIELD_REASONS, reasons)
    }
}
