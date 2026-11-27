package com.marfolog.noteswidgetformarkdown.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Play flavour: Markor's page in the Play Store app, or on the web when no store app answers (the
 * web link also covers a phone without Play). Same API as the FOSS twin.
 */
object MarkdownEditorStore {

    const val MARKOR_MARKET_URL = "market://details?id=net.gsantner.markor"
    const val MARKOR_WEB_URL = "https://play.google.com/store/apps/details?id=net.gsantner.markor"

    fun openMarkor(context: Context) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(MARKOR_MARKET_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            ProjectLinks.open(context, MARKOR_WEB_URL)
        }
    }
}
