package com.marfolog.noteswidgetformarkdown.presentation.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.domain.model.NoteSummary
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity

/**
 * How a tapped note gets opened.
 *
 * Obsidian is the default because that is what this started as, but the widget reads a folder of
 * ordinary Markdown files and there is no reason the folder has to belong to Obsidian.
 */
enum class OpenWith(val storageValue: String) {

    /** `obsidian://open?vault=…&file=…`. Needs the vault name worked out correctly. */
    Obsidian("obsidian"),

    /** Hand the file itself to whatever the user picked as their default for Markdown. */
    DefaultApp("default"),

    /** Same, but let Android ask every time. */
    AskEveryTime("ask"),

    /** The file itself, straight to Markor rather than whatever the default happens to be. */
    Markor("markor"),

    /** `logseq://graph/…?page=…`: Logseq opens pages by title, not by file. */
    Logseq("logseq");

    companion object {
        fun from(value: String?): OpenWith =
            entries.firstOrNull { it.storageValue == value } ?: Obsidian

        fun current(context: Context): OpenWith = from(
            context.getSharedPreferences(SetupActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .getString(SetupActivity.KEY_OPEN_WITH, null)
        )
    }
}

/** One way of opening a tapped note; [nextOpenStep] says what to try when it finds no app. */
internal enum class OpenStep { ObsidianLink, LogseqLink, MarkorFile, File, FileChooser }

/** Package of the app [openWith] opens notes in, or null when that is up to Android. */
internal fun packageOf(openWith: OpenWith): String? = when (openWith) {
    OpenWith.Obsidian -> OBSIDIAN_PACKAGE
    OpenWith.Markor -> MARKOR_PACKAGE
    OpenWith.Logseq -> LogseqLink.PACKAGE
    OpenWith.DefaultApp, OpenWith.AskEveryTime -> null
}

internal const val OBSIDIAN_PACKAGE = "md.obsidian"
internal const val MARKOR_PACKAGE = "net.gsantner.markor"

/**
 * The first way to try. An extra note outside the vault has no path Obsidian could resolve — a deep
 * link would open whatever note Obsidian had up last. The file itself can still be opened, so do that.
 */
internal fun openStepFor(
    openWith: OpenWith,
    note: NoteSummary,
    noteFolderPath: String?,
    logseqUsable: Boolean = true
): OpenStep = when (openWith) {
    OpenWith.Obsidian -> if (note.isExtra && noteFolderPath == null) OpenStep.File else OpenStep.ObsidianLink
    OpenWith.DefaultApp -> OpenStep.File
    OpenWith.AskEveryTime -> OpenStep.FileChooser
    OpenWith.Markor -> OpenStep.MarkorFile
    // A note outside a graph's journals or pages has no page Logseq could find; the file still opens.
    // Logseq 2 has no file graphs, so a link to it would resolve and then open nothing.
    OpenWith.Logseq -> if (logseqUsable && logseqPlaceOf(note) != null) OpenStep.LogseqLink else OpenStep.File
}

/** [openStepFor] for the setting and the Logseq version this phone has. */
internal fun firstOpenStep(context: Context, note: NoteSummary, noteFolderPath: String?): OpenStep = openStepFor(
    OpenWith.current(context), note, noteFolderPath, logseqUsable = !NotesApps.isLogseqDatabaseVersion(context)
)

internal fun logseqPlaceOf(note: NoteSummary): LogseqLink.Place? =
    LogseqLink.documentIdOf(note.fileUri)?.let(LogseqLink::placeOfFile)

/**
 * What to try after [failed] found no app to start, or null when nothing is left. Without Obsidian
 * the file itself goes to whatever opens Markdown; Android asks when there are several. The setting
 * is never changed on the way: it says what the user wants, not what this phone could do today.
 */
internal fun nextOpenStep(failed: OpenStep): OpenStep? = when (failed) {
    OpenStep.ObsidianLink, OpenStep.LogseqLink, OpenStep.MarkorFile -> OpenStep.File
    OpenStep.File, OpenStep.FileChooser -> null
}

/**
 * The intent behind tapping a note.
 *
 * For anything other than Obsidian we pass the document URI along with read and write permission.
 * Write matters: without it the other editor can show the note but not save it back, which is
 * worse than not opening it at all.
 */
internal fun noteOpenIntent(
    context: Context,
    note: NoteSummary,
    vaultName: String?,
    noteFolderPath: String?
): Intent = noteOpenIntent(
    context, firstOpenStep(context, note, noteFolderPath), note, vaultName, noteFolderPath
)

internal fun noteOpenIntent(
    context: Context,
    step: OpenStep,
    note: NoteSummary,
    vaultName: String?,
    noteFolderPath: String?
): Intent = when (step) {

    // CLEAR_TOP matters when Obsidian is already running: without it, some launches just bring
    // its existing window forward without delivering the new file — the app opens, but stays on
    // whatever note it already had up, which reads as "the wrong note opened".
    OpenStep.ObsidianLink -> Intent(
        Intent.ACTION_VIEW,
        Uri.parse(obsidianDeepLink(vaultName, noteFolderPath, note.fileName))
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    OpenStep.LogseqLink -> {
        val place = requireNotNull(logseqPlaceOf(note)) { "Not a Logseq page" }
        Intent(
            Intent.ACTION_VIEW,
            Uri.parse(LogseqLink.deepLink(place.graph, LogseqLink.pageTitle(note.fileName, place.kind)))
        ).setPackage(LogseqLink.PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }

    OpenStep.MarkorFile -> fileIntent(note).setPackage(MARKOR_PACKAGE)

    OpenStep.File -> fileIntent(note)

    OpenStep.FileChooser -> Intent.createChooser(
        fileIntent(note),
        context.getString(R.string.open_note_with)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

/**
 * The first way of opening [note] that some app on the phone takes, following [nextOpenStep]; null
 * when none does. For where an [android.content.ActivityNotFoundException] cannot be caught per step.
 */
internal fun openableNoteIntent(
    context: Context,
    note: NoteSummary,
    vaultName: String?,
    noteFolderPath: String?
): Intent? {
    var step: OpenStep? = firstOpenStep(context, note, noteFolderPath)
    while (step != null) {
        val intent = noteOpenIntent(context, step, note, vaultName, noteFolderPath)
        if (step == OpenStep.FileChooser || intent.resolveActivity(context.packageManager) != null) return intent
        step = nextOpenStep(step)
    }
    return null
}

/**
 * The + button with Logseq: Logseq makes its own pages, so it is asked to open one instead of a file
 * being written behind its back. In journals that is today's page; in pages, a new page called [newTitle],
 * which is only asked for there because finding a free name lists the folder.
 */
internal fun logseqNewPageIntent(place: LogseqLink.Place, newTitle: () -> String, today: java.time.LocalDate): Intent {
    val page = when (place.kind) {
        LogseqLink.Kind.Journals -> LogseqLink.journalTitle(today)
        LogseqLink.Kind.Pages -> newTitle()
    }
    return Intent(Intent.ACTION_VIEW, Uri.parse(LogseqLink.deepLink(place.graph, page)))
        .setPackage(LogseqLink.PACKAGE)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
}

/** A tap on the widget goes through [TrampolineActivity], which then opens [noteOpenIntent]. */
internal fun widgetNoteOpenIntent(
    context: Context,
    note: NoteSummary,
    vaultName: String?,
    noteFolderPath: String?
): Intent = TrampolineActivity.intent(context, note, vaultName, noteFolderPath)

private fun fileIntent(note: NoteSummary): Intent =
    Intent(Intent.ACTION_VIEW).apply {
        // Markdown has no universally recognised type on Android; text/markdown is what editors
        // register for, and the extension carries the rest.
        setDataAndType(Uri.parse(note.fileUri), "text/markdown")
        addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_ACTIVITY_NEW_TASK
        )
    }

/**
 * The folder to hand to [noteOpenIntent]. Folder notes share the notes folder's path; an extra
 * note has its own, and none at all when it lives outside the vault.
 */
internal fun noteFolderPathFor(
    note: NoteSummary,
    noteFolderPath: String?,
    extraNoteFolders: Map<String, String>
): String? = if (note.isExtra) extraNoteFolders[note.fileUri] else noteFolderPath

internal fun obsidianDeepLink(
    vaultName: String?,
    noteFolderPath: String?,
    fileName: String
): String = buildString {
    append("obsidian://open?")
    if (!vaultName.isNullOrEmpty()) {
        append("vault=${Uri.encode(vaultName)}&")
    }
    append("file=${Uri.encode(vaultRelativePath(noteFolderPath, fileName))}")
}
