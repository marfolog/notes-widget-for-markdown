package com.marfolog.noteswidgetformarkdown.presentation.onboarding

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.presentation.widget.NAMED_NOTES_APPS
import com.marfolog.noteswidgetformarkdown.presentation.widget.NotesApps
import com.marfolog.noteswidgetformarkdown.presentation.widget.OpenWith
import com.marfolog.noteswidgetformarkdown.presentation.widget.notesAppName

/**
 * Which notes app the guide asks about, on the folder step itself rather than as a step of its own:
 * one more screen before the folder, where most people already leave, would cost more than it tells.
 * Only apps on the phone are offered, plus "another app" for everything else.
 */
internal object NotesAppChoice {

    private const val STORAGE_AUTHORITY = "com.android.externalstorage.documents"

    /**
     * What the guide shows as picked: what was chosen before when the guide offers it, else the first
     * app installed. A choice made in settings ("ask every time") or an app since removed has no chip
     * here, and showing it would leave every chip unselected while the hint describes it.
     */
    fun current(context: Context): OpenWith {
        val stored = context.getSharedPreferences(SetupActivity.PREFS_NAME, Context.MODE_PRIVATE)
            .getString(SetupActivity.KEY_OPEN_WITH, null)
        return shownChoice(stored?.let(OpenWith::from), offered(context), NotesApps.suggested(context))
    }

    fun shownChoice(stored: OpenWith?, offered: List<OpenWith>, suggested: OpenWith): OpenWith =
        if (stored != null && stored in offered) stored else suggested

    fun store(context: Context, openWith: OpenWith) {
        context.getSharedPreferences(SetupActivity.PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(SetupActivity.KEY_OPEN_WITH, openWith.storageValue).apply()
    }

    /** The choices to show: installed named apps (Logseq 2 keeps no files, so not that), then any other. */
    fun offered(context: Context): List<OpenWith> = offered(installedNamed(context), NotesApps.isLogseqDatabaseVersion(context))

    private fun installedNamed(context: Context): List<OpenWith> =
        NAMED_NOTES_APPS.filter { NotesApps.isInstalled(context, it) == true }

    fun offered(installed: List<OpenWith>, logseqDatabase: Boolean): List<OpenWith> =
        installed.filterNot { it == OpenWith.Logseq && logseqDatabase } + OpenWith.DefaultApp

    /**
     * Whether to point at a Markdown editor: only when none of the named apps is there and nothing
     * else on the phone opens Markdown either, so a note tap would have nowhere to go.
     */
    fun shouldOfferEditor(namedInstalled: List<OpenWith>, anyEditor: Boolean): Boolean =
        namedInstalled.isEmpty() && !anyEditor

    /** Logseq 2 does not count as a named app, same as in [offered]: it cannot open a note file. */
    fun shouldOfferEditor(context: Context): Boolean = shouldOfferEditor(
        namedInstalled = offered(context) - OpenWith.DefaultApp,
        anyEditor = NotesApps.anyMarkdownEditor(context)
    )

    /** After coming back to the guide: a stored choice stays, otherwise the app now installed is suggested. */
    fun afterResume(stored: Boolean, current: OpenWith, suggested: OpenWith): OpenWith =
        if (stored) current else suggested

    fun hasStored(context: Context): Boolean =
        context.getSharedPreferences(SetupActivity.PREFS_NAME, Context.MODE_PRIVATE).contains(SetupActivity.KEY_OPEN_WITH)

    @StringRes
    fun folderHint(openWith: OpenWith): Int = when (openWith) {
        OpenWith.Obsidian -> R.string.onboarding_app_hint_obsidian
        OpenWith.Markor -> R.string.onboarding_app_hint_markor
        OpenWith.Logseq -> R.string.onboarding_app_hint_logseq
        OpenWith.DefaultApp, OpenWith.AskEveryTime -> R.string.onboarding_app_hint_other
    }

    /** Where the folder picker opens: Markor's default notebook, Documents for Logseq, else wherever. */
    fun pickerStart(openWith: OpenWith): Uri? = when (openWith) {
        OpenWith.Markor -> DocumentsContract.buildDocumentUri(STORAGE_AUTHORITY, "primary:Documents/markor")
        OpenWith.Logseq -> DocumentsContract.buildDocumentUri(STORAGE_AUTHORITY, "primary:Documents")
        else -> null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NotesAppChooser(
    offered: List<OpenWith>,
    selected: OpenWith,
    onSelect: (OpenWith) -> Unit,
    offerEditor: Boolean = false,
    onGetEditor: () -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.onboarding_app_question),
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            offered.forEach { app ->
                FilterChip(
                    selected = selected == app,
                    onClick = { onSelect(app) },
                    label = {
                        Text(stringResource(if (app == OpenWith.DefaultApp) R.string.onboarding_app_other else notesAppName(app)))
                    }
                )
            }
        }
        Text(
            text = stringResource(NotesAppChoice.folderHint(selected)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (offerEditor) {
            Text(
                text = stringResource(R.string.onboarding_no_editor),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onGetEditor) { Text(stringResource(R.string.onboarding_get_markor)) }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
