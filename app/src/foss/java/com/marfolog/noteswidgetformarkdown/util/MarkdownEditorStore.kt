package com.marfolog.noteswidgetformarkdown.util

import android.content.Context

/**
 * FOSS flavour: Markor's F-Droid page, in the browser. A browser needs no internet permission of
 * ours, which this build promises not to hold. Same API as the Play twin.
 */
object MarkdownEditorStore {

    const val MARKOR_URL = "https://f-droid.org/packages/net.gsantner.markor/"

    fun openMarkor(context: Context) = ProjectLinks.open(context, MARKOR_URL)
}
