package com.marfolog.noteswidgetformarkdown.presentation.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.data.preferences.FolderGrants
import com.marfolog.noteswidgetformarkdown.data.preferences.WidgetFolders
import com.marfolog.noteswidgetformarkdown.data.preferences.resolveWidgetFolder
import com.marfolog.noteswidgetformarkdown.data.preferences.sameFolder
import com.marfolog.noteswidgetformarkdown.data.preferences.validWidgetId
import com.marfolog.noteswidgetformarkdown.data.repository.FolderDiagnoser
import com.marfolog.noteswidgetformarkdown.domain.model.FolderDiagnosis
import com.marfolog.noteswidgetformarkdown.presentation.onboarding.ChoiceCard
import com.marfolog.noteswidgetformarkdown.presentation.onboarding.FolderStatusCard
import com.marfolog.noteswidgetformarkdown.presentation.onboarding.NotesAppChoice
import com.marfolog.noteswidgetformarkdown.presentation.onboarding.StatusCard
import com.marfolog.noteswidgetformarkdown.presentation.onboarding.StepLayout
import com.marfolog.noteswidgetformarkdown.presentation.onboarding.folderName
import com.marfolog.noteswidgetformarkdown.presentation.onboarding.rememberFolderSummary
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.presentation.setup.SubfolderPickerDialog
import com.marfolog.noteswidgetformarkdown.presentation.setup.launchSafely
import com.marfolog.noteswidgetformarkdown.presentation.setup.subfolderPickerStart
import com.marfolog.noteswidgetformarkdown.presentation.setup.widgetTitleOf
import com.marfolog.noteswidgetformarkdown.ui.theme.NotesWidgetForMarkdownTheme
import com.marfolog.noteswidgetformarkdown.ui.theme.ThemePreference
import com.marfolog.noteswidgetformarkdown.util.AppLog
import com.marfolog.noteswidgetformarkdown.util.Telemetry
import com.marfolog.noteswidgetformarkdown.util.UsageEvent
import com.marfolog.noteswidgetformarkdown.worker.NotesFolderObserverJob
import kotlinx.coroutines.launch

/**
 * Which folder one widget shows: the one the app uses, or one of its own.
 *
 * It is the widget's configure activity, so the system opens it when a widget is added where
 * configuration is not optional (Android 11) and from "Reconfigure" on a widget's long-press menu
 * (Android 12 and later); Settings opens it for a widget in the list. Either way it answers
 * with RESULT_OK and the widget id, and for a widget being added Back still counts as "same folder
 * as the app", so a widget is never lost to a closed screen.
 */
class WidgetFolderActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isNewWidget = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = validWidgetId(
            intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        )
        if (id == null || !widgetExists(id)) {
            AppLog.w(AREA, "Opened without a widget that exists, closing")
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        appWidgetId = id
        isNewWidget = !WidgetInventory.isKnown(this, id)
        // Decided now, so Back, a swipe away or a dying process all end the way Back should.
        setResult(if (backKeepsWidget(isNewWidget)) RESULT_OK else RESULT_CANCELED, resultIntent(id))

        enableEdgeToEdge()
        ThemePreference.load(this)
        setContent {
            NotesWidgetForMarkdownTheme(
                darkTheme = when (ThemePreference.mode) {
                    ThemePreference.Mode.Light -> false
                    ThemePreference.Mode.Dark -> true
                    ThemePreference.Mode.System -> isSystemInDarkTheme()
                }
            ) {
                WidgetFolderScreen(appWidgetId = id, onDone = ::save)
            }
        }
    }

    private fun widgetExists(id: Int): Boolean =
        runCatching { AppWidgetManager.getInstance(this).getAppWidgetInfo(id) != null }.getOrDefault(true)

    private fun resultIntent(id: Int) = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)

    /** [picked] is what the screen holds, [grants] every folder it took access to while open. */
    private fun save(choice: FolderChoice, picked: String?, grants: List<String>) {
        // Removed from the home screen while this was open: nothing left to write for it.
        if (!widgetExists(appWidgetId)) {
            setResult(RESULT_CANCELED)
            finish()
            return
        }
        val prefs = getSharedPreferences(SetupActivity.PREFS_NAME, MODE_PRIVATE)
        val appFolder = resolveWidgetFolder(
            null,
            prefs.getString(SetupActivity.KEY_NOTES_URI, null),
            prefs.getString(SetupActivity.KEY_VAULT_URI, null)
        ).uri
        val folders = WidgetFolders(this)
        val before = folders.folderOf(appWidgetId)
        val wanted = folderToSave(choice, picked, appFolder)
        if (wanted != null) folders.setFolder(appWidgetId, wanted, appFolder) else folders.clear(appWidgetId)
        val after = folders.folderOf(appWidgetId)
        val changed = folderChanged(before, after)

        // After the write, so what this widget no longer reads is not counted as still in use.
        if (changed) FolderGrants.releaseIfUnused(this, before)
        grants.forEach { FolderGrants.releaseIfUnused(this, it) }

        if (changed) {
            Telemetry.event(UsageEvent.WIDGET_FOLDER_SET, UsageEvent.PARAM_VALUE to folderEventValue(after))
            AppLog.i(AREA, "Widget folder is now ${folderEventValue(after)}")
            NotesFolderObserverJob.schedule(applicationContext)
            after?.let { FolderDiagnoser.forget(it) }
            // The notes it showed before belong to the other folder; showing them while it loads would be wrong.
            WidgetDataCache.forget(appWidgetId)
        }
        setResult(RESULT_OK, resultIntent(appWidgetId))
        lifecycleScope.launch {
            // The system sends no first update to a widget whose configure screen was open.
            if (isNewWidget) requestFirstUpdate(applicationContext, appWidgetId)
            NotesWidget.updateAll(applicationContext)
            finish()
        }
    }

    companion object {
        private const val AREA = "WidgetFolder"

        /** Opens the choice for [appWidgetId]; the same way the launcher's Reconfigure does. */
        fun intent(context: Context, appWidgetId: Int): Intent =
            Intent(context, WidgetFolderActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)

        private fun requestFirstUpdate(context: Context, appWidgetId: Int) {
            runCatching {
                val provider = AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)?.provider ?: return
                context.sendBroadcast(
                    Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .setComponent(provider)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
                )
            }.onFailure { AppLog.w(AREA, "Could not ask for the first update", it) }
        }
    }
}

@Composable
private fun WidgetFolderScreen(appWidgetId: Int, onDone: (FolderChoice, String?, List<String>) -> Unit) {
    val context = LocalContext.current
    val folders = remember { WidgetFolders(context) }
    val prefs = remember { context.getSharedPreferences(SetupActivity.PREFS_NAME, Context.MODE_PRIVATE) }
    val appFolder = remember {
        resolveWidgetFolder(
            null,
            prefs.getString(SetupActivity.KEY_NOTES_URI, null),
            prefs.getString(SetupActivity.KEY_VAULT_URI, null)
        ).uri
    }
    val appFolderName = remember(appFolder) { appFolder?.let { folderName(context, it) } }
    val ownNow = remember { folders.folderOf(appWidgetId) }
    // Which of the widgets this is, named as in Settings → Widgets, since two of them look alike here.
    val widgetTitle = remember { widgetTitleOf(context, appWidgetId) }

    // All of it saved, so a turn of the screen in the middle of a pick loses nothing.
    var choice by rememberSaveable { mutableStateOf(initialChoice(ownNow)) }
    var picked by rememberSaveable { mutableStateOf(ownNow) }
    var grants by rememberSaveable { mutableStateOf(ArrayList<String>()) }
    var accessFailed by rememberSaveable { mutableStateOf(false) }
    var sameAsAppNote by rememberSaveable { mutableStateOf(false) }
    var showSubfolders by rememberSaveable { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        // Cancelled: nothing changes.
        if (uri == null) return@rememberLauncherForActivityResult
        accessFailed = false
        sameAsAppNote = false
        val uriText = uri.toString()
        if (sameFolder(uriText, appFolder)) {
            // The app's own folder: nothing of its own to keep, the widget just follows the app.
            picked = null
            choice = FolderChoice.Shared
            sameAsAppNote = true
            return@rememberLauncherForActivityResult
        }
        if (!FolderGrants.take(context, uri)) {
            accessFailed = true
            return@rememberLauncherForActivityResult
        }
        grants = ArrayList(grants + uriText)
        FolderDiagnoser.forget(uriText)
        picked = uriText
        choice = FolderChoice.Own
    }
    val openPicker: (Uri?) -> Unit = { start -> picker.launchSafely(start) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            val summary = rememberFolderSummary(picked)
            StepLayout(
                titleRes = R.string.widget_folder_title,
                bodyRes = R.string.widget_folder_body,
                subtitle = widgetTitle,
                content = {
                    Column(
                        modifier = Modifier.selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ChoiceCard(
                            selected = choice == FolderChoice.Shared,
                            title = stringResource(R.string.widget_folder_shared),
                            description = appFolderName ?: stringResource(R.string.widget_folder_shared_none),
                            onSelect = { choice = FolderChoice.Shared }
                        )
                        ChoiceCard(
                            selected = choice == FolderChoice.Own,
                            title = stringResource(R.string.widget_folder_own),
                            description = summary?.name ?: stringResource(R.string.widget_folder_own_hint),
                            onSelect = { choice = FolderChoice.Own }
                        )
                    }
                    if (sameAsAppNote) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.widget_folder_same_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (accessFailed) {
                        Spacer(modifier = Modifier.height(12.dp))
                        StatusCard(
                            icon = Icons.Outlined.Folder,
                            title = null,
                            text = stringResource(R.string.widget_folder_access_failed),
                            warning = true
                        )
                    }
                    if (choice == FolderChoice.Own) {
                        Spacer(modifier = Modifier.height(12.dp))
                        if (summary != null) {
                            FolderStatusCard(summary)
                            Spacer(modifier = Modifier.height(12.dp))
                            if (summary.diagnosis is FolderDiagnosis.NotesInSubfolders) {
                                Button(onClick = { showSubfolders = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.pick_subfolder))
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            OutlinedButton(
                                onClick = { openPicker(NotesAppChoice.pickerStart(NotesAppChoice.current(context))) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.widget_folder_change)) }
                        } else {
                            Button(
                                onClick = { openPicker(NotesAppChoice.pickerStart(NotesAppChoice.current(context))) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(stringResource(R.string.widget_folder_choose)) }
                        }
                    }
                },
                buttons = {
                    // Always on: with nothing picked it keeps the widget on the app's folder.
                    Button(
                        onClick = { onDone(choice, picked, grants) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.widget_folder_done)) }
                }
            )

            val diagnosis = summary?.diagnosis
            if (showSubfolders && diagnosis is FolderDiagnosis.NotesInSubfolders) {
                SubfolderPickerDialog(
                    diagnosis = diagnosis,
                    onPick = { subfolder ->
                        showSubfolders = false
                        // The same picker, opened inside the subfolder: confirming it makes it the widget's folder.
                        openPicker(subfolderPickerStart(picked, subfolder))
                    },
                    onDismiss = { showSubfolders = false }
                )
            }
        }
    }
}
