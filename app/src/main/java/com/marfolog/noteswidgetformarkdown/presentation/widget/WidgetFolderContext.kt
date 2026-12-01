package com.marfolog.noteswidgetformarkdown.presentation.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.glance.LocalContext
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.util.UsageEvent

/** Which widget a composition draws and whether it reads a folder of its own. */
internal data class WidgetFolderContext(val appWidgetId: Int, val ownFolder: Boolean) {
    companion object {
        val None = WidgetFolderContext(0, false)
    }
}

/**
 * Provided once per widget instead of threaded through every composable: the + buttons and the
 * taps on a problem all need to know which widget they belong to.
 */
internal val LocalWidgetFolder = compositionLocalOf { WidgetFolderContext.None }

/**
 * Where a tap on "something is wrong with the folder" leads. A widget with its own folder goes to
 * that widget's folder choice, since the app's settings would change a folder it does not read.
 */
internal fun fixFolderIntent(context: Context, widget: WidgetFolderContext): Intent =
    if (widget.ownFolder && widget.appWidgetId > 0) {
        WidgetFolderActivity.intent(context, widget.appWidgetId).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    } else {
        SetupActivity.intent(context, UsageEvent.FROM_WIDGET)
    }

@Composable
internal fun fixFolderIntent(): Intent = fixFolderIntent(LocalContext.current, LocalWidgetFolder.current)
