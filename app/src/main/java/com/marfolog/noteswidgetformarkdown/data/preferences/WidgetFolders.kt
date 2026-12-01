package com.marfolog.noteswidgetformarkdown.data.preferences

import android.content.Context
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.util.KeyValueStore
import com.marfolog.noteswidgetformarkdown.util.SharedPreferencesStore
import java.net.URLDecoder

/**
 * The folder each widget shows when it is not the one the app uses, keyed by appWidgetId.
 *
 * A widget with no entry here reads the app's folder, exactly as every widget did before this
 * existed, so nothing is written for anyone who never opens the widget's folder choice. The same
 * goes for the fast note target: only a widget with its own folder keeps one of its own, because
 * the global target lives in the app's folder and would write into the wrong place.
 */
internal class WidgetFolders(private val store: KeyValueStore) {

    constructor(context: Context) : this(
        SharedPreferencesStore(context.getSharedPreferences(SetupActivity.PREFS_NAME, Context.MODE_PRIVATE))
    )

    fun folderOf(appWidgetId: Int): String? = store.getString(folderKey(appWidgetId))?.takeIf { it.isNotBlank() }

    fun fastTargetOf(appWidgetId: Int): String? = store.getString(fastTargetKey(appWidgetId))?.takeIf { it.isNotBlank() }

    /**
     * Gives the widget its own folder, or takes it back to the app's when [folderUri] is the same as
     * [appFolder]: storing it would make the widget stay on that folder after the app's moves on.
     * A changed folder drops the fast note target, which lived in the old one. Returns whether the
     * widget now has a folder of its own.
     */
    fun setFolder(appWidgetId: Int, folderUri: String, appFolder: String?): Boolean {
        val own = ownFolderToStore(folderUri, appFolder)
        if (own == null) {
            clear(appWidgetId)
            return false
        }
        if (folderOf(appWidgetId) != own) store.remove(fastTargetKey(appWidgetId))
        store.putString(folderKey(appWidgetId), own)
        return true
    }

    fun setFastTarget(appWidgetId: Int, noteUri: String) = store.putString(fastTargetKey(appWidgetId), noteUri)

    fun clearFastTarget(appWidgetId: Int) = store.remove(fastTargetKey(appWidgetId))

    /** Back to the app's folder. Returns the folder that was dropped, for the caller to give its access back. */
    fun clear(appWidgetId: Int): String? {
        val dropped = folderOf(appWidgetId)
        store.remove(folderKey(appWidgetId))
        store.remove(fastTargetKey(appWidgetId))
        return dropped
    }

    /** Widgets removed from the home screen: their entries go, and the folders dropped are returned for their access to be given back. */
    fun clearAll(appWidgetIds: Collection<Int>): List<String> = appWidgetIds.mapNotNull { clear(it) }.distinct()

    /** Every widget's own folder, for what has to look at all of them: the watcher and the access in use. */
    fun all(): Map<Int, String> = store.keys()
        .filter { it.startsWith(FOLDER_PREFIX) }
        .mapNotNull { key ->
            val id = key.removePrefix(FOLDER_PREFIX).toIntOrNull() ?: return@mapNotNull null
            folderOf(id)?.let { id to it }
        }
        .toMap()

    companion object {
        private const val FOLDER_PREFIX = "widget_folder_"
        private const val FAST_TARGET_PREFIX = "fast_target_"

        internal fun folderKey(appWidgetId: Int) = "$FOLDER_PREFIX$appWidgetId"
        internal fun fastTargetKey(appWidgetId: Int) = "$FAST_TARGET_PREFIX$appWidgetId"
    }
}

/** The system hands out 0 for "no widget"; anything below that is as unusable. */
internal fun validWidgetId(raw: Int): Int? = raw.takeIf { it > 0 }

/** Where a widget reads from: its own folder or the app's. */
internal data class WidgetFolder(val uri: String?, val isOwn: Boolean)

/**
 * The folder a widget shows. An own folder never falls back to the app's when it is unusable: the
 * widget then says so instead of quietly showing notes from somewhere else.
 */
internal fun resolveWidgetFolder(ownFolder: String?, appNotesFolder: String?, appVaultFolder: String?): WidgetFolder =
    if (ownFolder != null) {
        WidgetFolder(ownFolder, isOwn = true)
    } else {
        WidgetFolder(appNotesFolder ?: appVaultFolder, isOwn = false)
    }

/** Same document tree, whichever way the uri is written (`%3A` against `:`, a trailing slash). */
internal fun sameFolder(a: String?, b: String?): Boolean {
    if (a == null || b == null) return false
    return canonicalUri(a) == canonicalUri(b)
}

private fun canonicalUri(uri: String): String =
    runCatching { URLDecoder.decode(uri.replace("+", "%2B"), "UTF-8") }.getOrDefault(uri).trimEnd('/')

/** The uri to keep for a picked folder, null when picking it means "same as the app". */
internal fun ownFolderToStore(picked: String, appFolder: String?): String? =
    picked.takeIf { it.isNotBlank() && !sameFolder(it, appFolder) }

/**
 * Whether [uri] is still read by something, so its access must stay. [inUse] holds the app's
 * folders and every widget's; the caller writes the change first, so what was just dropped is no
 * longer in it.
 */
internal fun isFolderStillInUse(uri: String, inUse: Collection<String?>): Boolean =
    inUse.any { sameFolder(it, uri) }

/**
 * The fast note target a widget writes to. An own folder has its target of its own or none; the
 * app's folder keeps the global one exactly as before.
 */
internal fun fastTargetFor(appWidgetId: Int, folders: WidgetFolders, globalTarget: String?): String? =
    fastTargetForLaunch(appWidgetId, folders.folderOf(appWidgetId) != null, folders.fastTargetOf(appWidgetId), globalTarget)

/**
 * The same decision for a launch that may come without a widget at all. A widget with its own folder
 * and no target of its own yields null, so the screen asks inside that folder: falling back to
 * [globalTarget] would write the line into the app's file, in another folder, without a word.
 */
internal fun fastTargetForLaunch(widgetId: Int?, hasOwnFolder: Boolean, widgetTarget: String?, globalTarget: String?): String? =
    if (widgetId != null && hasOwnFolder) widgetTarget else globalTarget

/**
 * The folders the watcher looks at: the app's first, then the widgets', each once and at most
 * [max] so a long list never makes a check expensive.
 */
internal fun foldersToWatch(
    appFolder: String?,
    widgetFolders: Collection<String>,
    max: Int = MAX_WATCHED_FOLDERS
): List<String> {
    val result = ArrayList<String>()
    (listOfNotNull(appFolder) + widgetFolders.sorted()).forEach { uri ->
        if (result.size < max && result.none { sameFolder(it, uri) }) result.add(uri)
    }
    return result
}

internal const val MAX_WATCHED_FOLDERS = 8

/** One fingerprint for several folders, in the order [foldersToWatch] gives them. */
internal fun combineFingerprints(parts: List<String>): String = parts.joinToString("||")
