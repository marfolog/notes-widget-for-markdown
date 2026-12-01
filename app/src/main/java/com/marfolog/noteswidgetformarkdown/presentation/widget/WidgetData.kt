package com.marfolog.noteswidgetformarkdown.presentation.widget

import android.content.Context
import androidx.annotation.StringRes
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.data.preferences.ExtraNotesStore
import com.marfolog.noteswidgetformarkdown.data.preferences.NoteCardSettingsStore
import com.marfolog.noteswidgetformarkdown.data.preferences.WidgetFolder
import com.marfolog.noteswidgetformarkdown.data.preferences.WidgetFolders
import com.marfolog.noteswidgetformarkdown.data.preferences.resolveWidgetFolder
import com.marfolog.noteswidgetformarkdown.data.preferences.sameFolder
import com.marfolog.noteswidgetformarkdown.data.repository.FolderDiagnoser
import com.marfolog.noteswidgetformarkdown.data.repository.GitSyncStatusReader
import com.marfolog.noteswidgetformarkdown.data.repository.ObsidianVaultLocator
import com.marfolog.noteswidgetformarkdown.domain.model.FolderDiagnosis
import com.marfolog.noteswidgetformarkdown.domain.model.FolderNotFoundException
import com.marfolog.noteswidgetformarkdown.domain.model.GitSyncStatus
import com.marfolog.noteswidgetformarkdown.domain.model.CardAppearances
import com.marfolog.noteswidgetformarkdown.domain.model.NoteSummary
import com.marfolog.noteswidgetformarkdown.domain.usecase.GetNotesUseCase
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.util.AppLog
import com.marfolog.noteswidgetformarkdown.util.AppClock
import com.marfolog.noteswidgetformarkdown.util.RateReminder
import com.marfolog.noteswidgetformarkdown.util.SyncProblemReport
import kotlinx.coroutines.flow.firstOrNull
import org.koin.java.KoinJavaComponent.get

internal sealed interface WidgetState {
    data object Uninitialized : WidgetState
    data object PermissionLost : WidgetState
    /** The folder is gone (deleted, renamed, storage removed), as opposed to merely unreadable. */
    data object FolderMissing : WidgetState
    /** [moreCount] notes did not fit under [MAX_WIDGET_NOTES] and are left out. */
    data class Success(val notes: List<NoteSummary>, val moreCount: Int = 0) : WidgetState
    data class Empty(val hint: EmptyHint = EmptyHint.None) : WidgetState
    data class Error(val message: String) : WidgetState
}

/** What an empty widget can tell about why it is empty; each one besides [None] leads to settings. */
internal enum class EmptyHint {
    None, NotesInSubfolders, NoMarkdown, EmptyFolder;

    /** Whether tapping the message opens settings, where the folder can be changed. */
    val opensSettings: Boolean get() = this == NotesInSubfolders || this == NoMarkdown
}

/** What the widget says in place of "No notes found" once the folder has been looked into. */
internal fun emptyHintFor(diagnosis: FolderDiagnosis): EmptyHint = when (diagnosis) {
    is FolderDiagnosis.NotesInSubfolders -> EmptyHint.NotesInSubfolders
    is FolderDiagnosis.NoMarkdown -> EmptyHint.NoMarkdown
    FolderDiagnosis.EmptyFolder -> EmptyHint.EmptyFolder
    // Notes found contradict an empty list (the folder changed in between) and no access has its own
    // state, so neither has anything better to say than the plain message.
    is FolderDiagnosis.HasNotes, FolderDiagnosis.NoAccess -> EmptyHint.None
}

@StringRes
internal fun emptyMessageRes(hint: EmptyHint): Int = when (hint) {
    EmptyHint.NotesInSubfolders -> R.string.widget_notes_in_subfolders
    EmptyHint.NoMarkdown -> R.string.widget_no_markdown
    EmptyHint.EmptyFolder -> R.string.widget_folder_empty
    EmptyHint.None -> R.string.widget_no_notes
}

/**
 * How many notes a widget shows at most. A widget is one set of RemoteViews sent to the launcher;
 * with a few hundred cards that grew past what the launcher accepts and the widget showed only
 * "Can't show content" (180 still fit, 330 did not). With an exact size mode the launcher gets one
 * layout per size it reports, so the same notes can travel twice; this keeps well under the limit.
 * Nobody scrolls that far in a widget anyway.
 */
internal const val MAX_WIDGET_NOTES = 60

/**
 * Extra notes are there because the user added them one by one, so they all stay and only folder
 * notes are cut, from the end, to what [max] leaves after them. The order is kept as it is.
 */
internal fun cappedForWidget(notes: List<NoteSummary>, max: Int = MAX_WIDGET_NOTES): WidgetState.Success {
    var folderRoom = (max - notes.count { it.isExtra }).coerceAtLeast(0)
    val kept = notes.filter { it.isExtra || folderRoom-- > 0 }
    return WidgetState.Success(kept, moreCount = notes.size - kept.size)
}

/** Everything a widget needs to render, so both widget flavours read the vault identically. */
internal data class WidgetData(
    val state: WidgetState,
    val vaultName: String?,
    val noteFolderPath: String?,
    val cardAppearances: CardAppearances,
    val gitSyncStatus: GitSyncStatus?,
    /** Vault-relative folder of each extra note inside the vault, keyed by its uri. */
    val extraNoteFolders: Map<String, String> = emptyMap(),
    val bottomBarChip: BottomBarChip = BottomBarChip.None,
    val showAddButtons: Boolean = true,
    /** Which widget this is for, and whether it reads a folder of its own; taps on its problems lead by that. */
    val widgetFolder: WidgetFolderContext = WidgetFolderContext.None
)

/**
 * Last data either widget flavour has successfully shown, kept outside any one Glance session.
 *
 * Every refresh now deliberately kills and restarts the session (see forceFreshGlanceSession),
 * which throws away whatever a `remember` inside provideContent was holding. Without this, that
 * meant every single refresh — even a sub-second one — showed a full loading screen, because the
 * new composition genuinely had no data to show yet. Holding the last result here lets a fresh
 * composition start from what was already on screen and reload quietly in the background instead.
 */
internal object WidgetDataCache {
    private val byWidget = java.util.concurrent.ConcurrentHashMap<Int, WidgetData>()

    /** Per widget, so one that reads another folder never flashes its neighbour's notes while it loads. */
    fun last(appWidgetId: Int): WidgetData? = byWidget[appWidgetId]

    fun put(appWidgetId: Int, data: WidgetData) {
        byWidget[appWidgetId] = data
    }

    fun forget(appWidgetId: Int) {
        byWidget.remove(appWidgetId)
    }
}

internal suspend fun loadWidgetData(context: Context, appWidgetId: Int): WidgetData {
    val prefs = context.getSharedPreferences(SetupActivity.PREFS_NAME, Context.MODE_PRIVATE)
    val folder = resolveWidgetFolder(
        WidgetFolders(context).folderOf(appWidgetId),
        prefs.getString(SetupActivity.KEY_NOTES_URI, null),
        prefs.getString(SetupActivity.KEY_VAULT_URI, null)
    )
    val folderUri = folder.uri
    val ownFolderLost = folder.isOwn && !hasReadGrant(context, folderUri)

    // Obsidian resolves notes by vault name + path relative to the vault root. The picked
    // folder is often a subfolder, so prefer the detected vault over the stored names.
    val detectedVault = ObsidianVaultLocator(context).locate()
    val (vaultName, noteFolderPath) = vaultLinkFor(prefs, folder, detectedVault)

    val cardSettingsStore = NoteCardSettingsStore(context)
    // Jak uzivatel synchronizuje. Stara volba "zobrazovat cip" se prevede na rezim, at se
    // nikomu po aktualizaci nic nezmeni pod rukama.
    val syncMode = prefs.getString(SetupActivity.KEY_SYNC_MODE, null)
        ?: if (prefs.getBoolean(SetupActivity.KEY_SHOW_GIT_STATUS, true)) "git" else "none"

    // Before the cap: what the sync time and the extra notes' folders are worked out from.
    var allNotes: List<NoteSummary> = emptyList()
    val state: WidgetState = if (folderUri.isNullOrEmpty()) {
        WidgetState.Uninitialized
    } else if (ownFolderLost) {
        // Its own folder is gone or its access was taken back: say so rather than show the app's notes.
        WidgetState.PermissionLost
    } else {
        runCatching {
            val getNotesUseCase = get<GetNotesUseCase>(GetNotesUseCase::class.java)
            // Extra notes belong to the app's folder; a widget with a folder of its own shows only that folder.
            val extras = if (folder.isOwn) emptyList() else ExtraNotesStore(context).getAll()
            val notes = cardSettingsStore.applyOrder(
                getNotesUseCase(folderUri, extras).firstOrNull() ?: emptyList()
            )
            allNotes = notes
            if (notes.isEmpty()) {
                // Looked into only now, when there is nothing to show: a widget with notes never pays for it.
                val diagnosis = FolderDiagnoser(context).diagnose(folderUri)
                if (folder.isOwn && diagnosis == FolderDiagnosis.NoAccess) {
                    WidgetState.PermissionLost
                } else {
                    WidgetState.Empty(emptyHintFor(diagnosis))
                }
            } else {
                cappedForWidget(notes)
            }
        }.getOrElse { e -> widgetStateForFailure(e) }
    }

    // Mimo git nemame co cist, tak vezmeme cas nejnovejsi poznamky. Az po nacteni seznamu,
    // aby se slozka nechodila prochazet dvakrat.
    val gitSyncStatus: GitSyncStatus? = when (syncMode) {
        "git" -> GitSyncStatusReader(context).read(prefs.getString(SetupActivity.KEY_VAULT_URI, null))
        // Extra notes live outside the synced folder, so they say nothing about the sync.
        "other" -> allNotes
            .filterNot { it.isExtra }
            .maxOfOrNull { it.lastModified }
            ?.takeIf { it > 0 }
            ?.let { GitSyncStatus.FileActivity(it) }
        else -> null
    }

    // Worked out once here rather than per tap: each extra note can sit in a different folder of
    // the vault, or outside it altogether.
    val extraNoteFolders = detectedVault?.let { vault ->
        allNotes
            .filter { it.isExtra }
            .mapNotNull { note ->
                ObsidianVaultLocator.folderOfNote(vault, note.fileUri)?.let { note.fileUri to it }
            }
            .toMap()
    }.orEmpty()

    // The sync label compares with the times of files, which are real; the rate chip counts days of use.
    val now = System.currentTimeMillis()
    val syncLabel = gitSyncStatus?.let {
        GitSyncLabel.format(
            it,
            now,
            prefs.getInt(SetupActivity.KEY_STALE_HOURS, GitSyncLabel.DEFAULT_STALE_HOURS)
        )
    }
    if (syncLabel != null) SyncProblemReport.reportOnce(context, syncLabel.trouble)
    val rateChipWindow = RateReminder.openWindow(context, AppClock.now()).takeIf { state.isUsable() }
    val bottomBarChip = bottomBarChip(rateChipWindow != null, syncLabel)
    if (bottomBarChip is BottomBarChip.Rate) RateReminder.reportShownOnce(context, rateChipWindow)

    AppLog.d(
        "WidgetData",
        "vault=${vaultName ?: "?"} folder=${noteFolderPath ?: "?"} own=${folder.isOwn} " +
            "state=${state::class.simpleName} git=${gitSyncStatus?.let { it::class.simpleName } ?: "off"}"
    )
    return WidgetData(
        state = state,
        vaultName = vaultName,
        noteFolderPath = noteFolderPath,
        cardAppearances = CardAppearances(cardSettingsStore.getAll(), CardDefaults.get(context)),
        gitSyncStatus = gitSyncStatus,
        extraNoteFolders = extraNoteFolders,
        bottomBarChip = bottomBarChip,
        showAddButtons = AddButtons.isShown(context),
        widgetFolder = WidgetFolderContext(appWidgetId, folder.isOwn)
    )
}

/**
 * Vault name and folder path an Obsidian link is built from. A folder of its own is not the one the
 * stored names and path were worked out for: it gets a vault link only when it sits inside the
 * vault found, and is opened as a plain file otherwise. Never the app's stored path for an own folder.
 */
internal fun vaultLinkFor(
    prefs: android.content.SharedPreferences,
    folder: WidgetFolder,
    detectedVault: ObsidianVaultLocator.Vault?
): Pair<String?, String?> {
    val relative = detectedVault?.let { ObsidianVaultLocator.relativePath(it.documentId, folder.uri) }
    return if (folder.isOwn) {
        // A folder outside the vault has no vault-relative path, so no vault name either.
        if (relative == null) null to null else detectedVault.name to relative
    } else {
        (detectedVault?.name ?: prefs.getString(SetupActivity.KEY_VAULT_NAME, null)) to
            (relative ?: prefs.getString(SetupActivity.KEY_NOTE_FOLDER_PATH, null))
    }
}

/**
 * What a failed read means for the widget: a folder that is gone and access that was taken back each
 * lead a tap to where the folder is chosen, any other failure is shown as it is.
 */
internal fun widgetStateForFailure(e: Throwable): WidgetState {
    val message = e.message ?: "Unknown error"
    return when {
        e is FolderNotFoundException -> WidgetState.FolderMissing
        message.contains("permission", ignoreCase = true) || e is SecurityException -> WidgetState.PermissionLost
        else -> WidgetState.Error(message)
    }
}

/** Whether tapping what the widget says leads to where its folder can be chosen again. */
internal fun WidgetState.opensFolderFix(): Boolean = when (this) {
    is WidgetState.Uninitialized, is WidgetState.PermissionLost, is WidgetState.FolderMissing -> true
    is WidgetState.Empty -> hint.opensSettings
    is WidgetState.Error, is WidgetState.Success -> false
}

/** Why a widget's own folder cannot be read, for the list in settings; null when it can. */
internal enum class OwnFolderProblem { NoAccess, Missing }

/**
 * The check [loadWidgetData] makes for a widget's own folder: its read access, then whether the
 * folder still exists. The second one asks the storage provider, so call it off the main thread.
 * A check that itself fails says nothing, rather than claim a problem.
 */
internal fun ownFolderProblem(context: Context, folderUri: String): OwnFolderProblem? {
    if (!hasReadGrant(context, folderUri)) return OwnFolderProblem.NoAccess
    val exists = runCatching {
        androidx.documentfile.provider.DocumentFile.fromTreeUri(context, android.net.Uri.parse(folderUri))?.exists() ?: false
    }.getOrNull()
    return if (exists == false) OwnFolderProblem.Missing else null
}

private fun hasReadGrant(context: Context, folderUri: String?): Boolean {
    if (folderUri == null) return false
    return runCatching {
        context.contentResolver.persistedUriPermissions.any { it.isReadPermission && sameFolder(it.uri.toString(), folderUri) }
    }.getOrDefault(true)
}

private fun WidgetState.isUsable(): Boolean =
    this !is WidgetState.Uninitialized && this !is WidgetState.PermissionLost && this !is WidgetState.FolderMissing
