package com.marfolog.noteswidgetformarkdown.presentation.widget

import android.provider.DocumentsContract
import java.time.LocalDate

import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.data.preferences.WidgetFolder
import com.marfolog.noteswidgetformarkdown.data.preferences.WidgetFolders
import com.marfolog.noteswidgetformarkdown.data.preferences.resolveWidgetFolder
import com.marfolog.noteswidgetformarkdown.data.preferences.validWidgetId
import com.marfolog.noteswidgetformarkdown.data.repository.ObsidianVaultLocator
import com.marfolog.noteswidgetformarkdown.domain.model.NoteSummary
import com.marfolog.noteswidgetformarkdown.domain.usecase.CreateNoteUseCase
import com.marfolog.noteswidgetformarkdown.presentation.consent.ReportingConsentDialog
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.ui.theme.NotesWidgetForMarkdownTheme
import com.marfolog.noteswidgetformarkdown.util.AfterNoteChoice
import com.marfolog.noteswidgetformarkdown.util.AfterNotePrompt
import com.marfolog.noteswidgetformarkdown.util.AppLog
import com.marfolog.noteswidgetformarkdown.util.RatingPrompt
import com.marfolog.noteswidgetformarkdown.util.Telemetry
import com.marfolog.noteswidgetformarkdown.util.UsageEvent
import kotlinx.coroutines.launch
import org.koin.java.KoinJavaComponent.get

/**
 * Behind the + button on the widget.
 *
 * The previous approach asked Obsidian to create the note, with a path computed relative to the
 * vault root. When the vault could not be located — which SAF makes easy to happen, since it
 * cannot see above a granted folder — that path came out wrong and the note landed at the vault
 * root instead of the folder the widget reads. Creating the file ourselves, directly in the
 * folder we already hold write access to, cannot land anywhere else: it is the same folder
 * either way. Opening it afterwards goes through the usual [noteOpenIntent], so it still respects
 * the Obsidian / default app / ask-every-time setting.
 *
 * Once the file exists a single thing may come first — the reporting question, Google's review card
 * or the app's own rating dialog — and the editor opens after it, whatever the answer. When nothing
 * is due the editor opens at once.
 */
class AddNoteActivity : ComponentActivity() {

    private var askForConsent by mutableStateOf(false)
    private var askForRating by mutableStateOf(false)
    private var pendingFolderUri: String? = null
    private var pendingNoteUri: String? = null
    private lateinit var afterNote: AfterNoteAsk
    private var creating = false
    private var widgetFolder = WidgetFolder(null, isOwn = false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        afterNote = AfterNoteAsk(this, lifecycleScope, UsageEvent.FROM_AFTER_NEW_NOTE)
        setContent {
            NotesWidgetForMarkdownTheme {
                if (askForConsent) {
                    ReportingConsentDialog(onAnswered = { lifecycleScope.launch { openPendingNote(rated = false) } })
                }
                if (askForRating) {
                    AfterNoteRatingHost(
                        from = UsageEvent.FROM_AFTER_NEW_NOTE,
                        onClose = { choice ->
                            lifecycleScope.launch { openPendingNote(rated = choice == AfterNoteChoice.Rate) }
                        }
                    )
                }
            }
        }

        // The intent survives a turn, so the choice is made again before anything is restored.
        val prefs = getSharedPreferences(SetupActivity.PREFS_NAME, MODE_PRIVATE)
        // The widget the tap came from decides the folder: its own, or the app's as ever.
        widgetFolder = resolveWidgetFolder(
            validWidgetId(intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID))
                ?.let { WidgetFolders(this).folderOf(it) },
            prefs.getString(SetupActivity.KEY_NOTES_URI, null),
            prefs.getString(SetupActivity.KEY_VAULT_URI, null)
        )

        // Turned or recreated with the note already made: carry on with that one, never make another.
        if (savedInstanceState?.getString(STATE_NOTE_URI) != null) {
            pendingFolderUri = savedInstanceState.getString(STATE_FOLDER_URI)
            pendingNoteUri = savedInstanceState.getString(STATE_NOTE_URI)
            askForConsent = savedInstanceState.getBoolean(STATE_ASK_CONSENT)
            askForRating = savedInstanceState.getBoolean(STATE_ASK_RATING)
            if (!askForConsent && !askForRating) lifecycleScope.launch { openPendingNote(rated = false) }
            return
        }

        // Turned while the file was being made: whether it was is not known, so make no second one.
        if (savedInstanceState?.getBoolean(STATE_CREATING) == true) {
            finish()
            return
        }

        val folderUri = widgetFolder.uri
        if (folderUri == null) {
            AppLog.w(AREA, "No folder configured, nothing to create the note in")
            finish()
            return
        }

        if (openInLogseq(folderUri)) return

        creating = true
        lifecycleScope.launch {
            val title = uniqueTitle(folderUri)
            val createNoteUseCase = get<CreateNoteUseCase>(CreateNoteUseCase::class.java)
            val created = createNoteUseCase(folderUri, title, "")

            creating = false
            created.onSuccess { noteUri ->
                Telemetry.event(UsageEvent.NOTE_CREATED)
                // The provider's own uri, not a guess built from the title: on a name collision
                // — which a stale listFiles() cache can hide from uniqueTitle() — the provider is
                // free to pick a different name than the one asked for, and looking the file back
                // up by that name would find someone else's file instead of the one just written.
                pendingFolderUri = folderUri
                pendingNoteUri = noteUri
                afterCreated()
            }.onFailure { error ->
                AppLog.e(AREA, "Failed to create note", error)
                Toast.makeText(this@AddNoteActivity, R.string.new_note_failed, Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    /** True when Logseq took the new page; see [logseqNewPageIntent]. */
    private fun openInLogseq(folderUri: String): Boolean {
        if (OpenWith.current(this) != OpenWith.Logseq || NotesApps.isLogseqDatabaseVersion(this)) return false
        val treeId = runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(folderUri)) }.getOrNull() ?: return false
        val place = LogseqLink.placeOfFolder(treeId) ?: return false
        val intent = logseqNewPageIntent(place, { uniqueTitle(folderUri) }, LocalDate.now())
        return try {
            startActivity(intent)
            Telemetry.event(UsageEvent.NOTE_HANDED_TO_APP, UsageEvent.PARAM_TARGET to UsageEvent.TARGET_LOGSEQ)
            AppLog.d(AREA, "Asked Logseq for a new ${place.kind} page")
            finish()
            true
        } catch (e: ActivityNotFoundException) {
            AppLog.w(AREA, "Logseq is not there, creating the file instead", e)
            false
        }
    }

    private suspend fun afterCreated() {
        when (afterNote.decide(saved = true)) {
            AfterNotePrompt.Consent -> askForConsent = true
            AfterNotePrompt.Rating -> askForRating = true
            AfterNotePrompt.NativeReview -> {
                afterNote.launchNativeReview()
                openPendingNote(rated = false)
            }
            AfterNotePrompt.None -> openPendingNote(rated = false)
        }
    }

    /** After a rate the store opens over the editor; see [newNoteLaunchOrder]. */
    private suspend fun openPendingNote(rated: Boolean) {
        askForConsent = false
        askForRating = false
        val folderUri = pendingFolderUri
        val noteUri = pendingNoteUri
        pendingFolderUri = null
        pendingNoteUri = null
        if (folderUri == null || noteUri == null) {
            finish()
            return
        }
        openNewNote(folderUri, noteUri, rated)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_FOLDER_URI, pendingFolderUri)
        outState.putString(STATE_NOTE_URI, pendingNoteUri)
        outState.putBoolean(STATE_ASK_CONSENT, askForConsent)
        outState.putBoolean(STATE_ASK_RATING, askForRating)
        outState.putBoolean(STATE_CREATING, creating)
    }

    /**
     * `New Note.md`, then `New Note 2.md`, `New Note 3.md`… This is a best-effort suggestion,
     * not a guarantee — [listFiles] can be a stale SAF cache, so the name asked for might
     * already exist by the time the file is actually created. That is fine: the code that opens
     * the note afterwards uses the uri the provider hands back, not this guess, so a collision
     * here costs nothing worse than a gap in the numbering.
     */
    private fun uniqueTitle(folderUri: String): String {
        // A widget's own folder can have lost its access; the create call that follows then fails
        // with a message, which is better than a crash here.
        val existingNames = runCatching {
            DocumentFile.fromTreeUri(this, Uri.parse(folderUri))?.listFiles()?.mapNotNull { it.name }.orEmpty().toSet()
        }.getOrDefault(emptySet())
        return nextAvailableTitle(getString(R.string.widget_new_note_name), existingNames)
    }

    private suspend fun openNewNote(folderUri: String, noteUri: String, rated: Boolean) {
        val note = DocumentFile.fromSingleUri(this, Uri.parse(noteUri))
        if (note == null || !note.exists()) {
            AppLog.w(AREA, "Created note uri does not resolve to a file")
            finish()
            return
        }
        // The file's own name, not the one that was asked for — see the comment where this is
        // called for why those can differ.
        val actualTitle = note.name?.removeSuffix(".md").orEmpty()
        val summary = NoteSummary(
            id = noteUri,
            title = actualTitle,
            preview = "",
            fileUri = noteUri,
            fileName = note.name.orEmpty(),
            lastModified = note.lastModified()
        )

        // Vault name and folder path only decide the Obsidian deep link, which is one of three
        // ways this can open — the file itself is already in the right place regardless of
        // whether this lookup succeeds.
        val prefs = getSharedPreferences(SetupActivity.PREFS_NAME, MODE_PRIVATE)
        val (vaultName, noteFolderPath) = vaultLinkFor(
            prefs,
            WidgetFolder(folderUri, widgetFolder.isOwn),
            ObsidianVaultLocator(this).locate()
        )

        val intent = openableNoteIntent(this, summary, vaultName, noteFolderPath)
            ?: noteOpenIntent(this, summary, vaultName, noteFolderPath)
        AppLog.d(
            AREA,
            "Opening: uri=${intent.data} vaultName=$vaultName folderPath=$noteFolderPath title=$actualTitle"
        )
        val launch = newNoteLaunchOrder(rated, intent, RatingPrompt.ratePageIntent(this))
        runCatching {
            startActivities(launch.toTypedArray())
        }.onFailure { e ->
            if (e is ActivityNotFoundException) {
                Toast.makeText(this, R.string.no_app_opens_notes, Toast.LENGTH_LONG).show()
                if (rated) RatingPrompt.openRatePage(this)
            } else {
                AppLog.w(AREA, "Could not open the new note", e)
            }
        }

        NotesWidget.updateAll(this)
        finish()
    }

    private companion object {
        const val AREA = "AddNote"
        const val STATE_FOLDER_URI = "pending_folder_uri"
        const val STATE_NOTE_URI = "pending_note_uri"
        const val STATE_ASK_CONSENT = "ask_consent"
        const val STATE_ASK_RATING = "ask_rating"
        const val STATE_CREATING = "creating"
    }
}

/**
 * Pure so it can be tested without a device: no Android types, no SAF. `existingNames` includes
 * the `.md` extension, matching what [DocumentFile.getName] returns.
 */
internal fun nextAvailableTitle(base: String, existingNames: Set<String>): String {
    if ("$base.md" !in existingNames) return base
    var n = 2
    while ("$base $n.md" in existingNames) n++
    return "$base $n"
}
