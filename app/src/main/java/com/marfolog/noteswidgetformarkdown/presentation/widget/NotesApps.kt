package com.marfolog.noteswidgetformarkdown.presentation.widget

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.annotation.StringRes
import com.marfolog.noteswidgetformarkdown.R

/** The notes apps the guide and settings offer by name, in the order they are shown. */
internal val NAMED_NOTES_APPS = listOf(OpenWith.Obsidian, OpenWith.Markor, OpenWith.Logseq)

@StringRes
internal fun notesAppName(openWith: OpenWith): Int = when (openWith) {
    OpenWith.Obsidian -> R.string.open_with_obsidian
    OpenWith.Markor -> R.string.open_with_markor
    OpenWith.Logseq -> R.string.open_with_logseq
    OpenWith.DefaultApp -> R.string.open_with_default
    OpenWith.AskEveryTime -> R.string.open_with_ask
}

/** What the phone has of the apps; null for the choices that are no particular app. */
internal object NotesApps {

    fun isInstalled(context: Context, openWith: OpenWith): Boolean? =
        packageOf(openWith)?.let { versionName(context, it) != null }

    fun versionName(context: Context, packageName: String): String? = runCatching {
        context.packageManager.getPackageInfo(packageName, 0).versionName ?: ""
    }.getOrElse { e -> if (e is PackageManager.NameNotFoundException) null else "" }

    /** Logseq 2 is installed under the same package as the file based Logseq it replaced. */
    fun isLogseqDatabaseVersion(context: Context): Boolean =
        LogseqLink.isDatabaseVersion(versionName(context, LogseqLink.PACKAGE))

    /** Whether any app on the phone opens a Markdown file at all. */
    fun anyMarkdownEditor(context: Context): Boolean =
        Intent(Intent.ACTION_VIEW).setType("text/markdown")
            .let { context.packageManager.queryIntentActivities(it, 0).isNotEmpty() }

    /** The app the guide should start on: the first named one installed, else any editor. */
    fun suggested(context: Context): OpenWith =
        NAMED_NOTES_APPS.firstOrNull { isInstalled(context, it) == true && !(it == OpenWith.Logseq && isLogseqDatabaseVersion(context)) }
            ?: OpenWith.DefaultApp
}
