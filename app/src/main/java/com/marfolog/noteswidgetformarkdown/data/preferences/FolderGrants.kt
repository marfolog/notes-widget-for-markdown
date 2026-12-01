package com.marfolog.noteswidgetformarkdown.data.preferences

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.util.AppLog

/**
 * Taking and giving back the access to folders now that a widget can hold one of its own.
 *
 * The app's folder, the vault, the git root and every widget's folder can all be the same tree, and
 * the system keeps one grant per tree: giving it back for one reader would cut off the others.
 */
internal object FolderGrants {

    private const val AREA = "FolderGrants"
    private const val READ_WRITE = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    /** Keeps the access across restarts. False when the provider refuses, which the caller tells the user. */
    fun take(context: Context, uri: Uri): Boolean = runCatching {
        context.contentResolver.takePersistableUriPermission(uri, READ_WRITE)
    }.onFailure { AppLog.w(AREA, "Could not keep access to a folder", it) }.isSuccess

    /** Gives the access to [folderUri] back unless the app or a widget still reads it. Never throws. */
    fun releaseIfUnused(context: Context, folderUri: String?) {
        if (folderUri.isNullOrBlank()) return
        runCatching {
            val prefs = context.getSharedPreferences(SetupActivity.PREFS_NAME, Context.MODE_PRIVATE)
            val inUse = listOf(
                prefs.getString(SetupActivity.KEY_NOTES_URI, null),
                prefs.getString(SetupActivity.KEY_VAULT_URI, null),
                prefs.getString(SetupActivity.KEY_GIT_ROOT_URI, null)
            ) + WidgetFolders(context).all().values
            if (isFolderStillInUse(folderUri, inUse)) return
            context.contentResolver.releasePersistableUriPermission(Uri.parse(folderUri), READ_WRITE)
        }.onFailure { AppLog.w(AREA, "Could not give back access to a folder", it) }
    }
}
