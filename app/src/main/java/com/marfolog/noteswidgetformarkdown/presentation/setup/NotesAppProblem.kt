package com.marfolog.noteswidgetformarkdown.presentation.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.presentation.widget.NotesApps
import com.marfolog.noteswidgetformarkdown.presentation.widget.OpenWith
import com.marfolog.noteswidgetformarkdown.presentation.widget.notesAppName

@StringRes
internal fun openWithHint(openWith: OpenWith): Int = when (openWith) {
    OpenWith.Obsidian -> R.string.open_with_hint_obsidian
    OpenWith.Markor -> R.string.open_with_hint_markor
    OpenWith.Logseq -> R.string.open_with_hint_logseq
    OpenWith.DefaultApp -> R.string.open_with_hint_default
    OpenWith.AskEveryTime -> R.string.open_with_hint_ask
}

/** What stops [openWith] from working on this phone, or null. */
internal enum class NotesAppProblemKind { NotInstalled, LogseqDatabase, NoEditorAtAll }

internal fun notesAppProblem(installed: Boolean?, logseqDatabase: Boolean, anyEditor: Boolean, openWith: OpenWith): NotesAppProblemKind? = when {
    installed == false -> NotesAppProblemKind.NotInstalled
    openWith == OpenWith.Logseq && logseqDatabase -> NotesAppProblemKind.LogseqDatabase
    installed == null && !anyEditor -> NotesAppProblemKind.NoEditorAtAll
    else -> null
}

/**
 * Says so when the chosen app cannot open notes here: it is not installed (any more), it is Logseq 2,
 * which keeps no files, or nothing on the phone opens Markdown. Checked again each time settings
 * is resumed, so it follows an app installed or removed meanwhile.
 */
@Composable
internal fun NotesAppProblem(openWith: OpenWith) {
    val context = LocalContext.current
    fun check() = notesAppProblem(
        installed = NotesApps.isInstalled(context, openWith),
        logseqDatabase = openWith == OpenWith.Logseq && NotesApps.isLogseqDatabaseVersion(context),
        anyEditor = NotesApps.anyMarkdownEditor(context),
        openWith = openWith
    )
    var problem by remember(openWith) { mutableStateOf(check()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, openWith) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) problem = check()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val shown = problem ?: return
    val name = stringResource(notesAppName(openWith))
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = when (shown) {
            NotesAppProblemKind.NotInstalled -> stringResource(R.string.notes_app_not_installed, name)
            NotesAppProblemKind.LogseqDatabase -> stringResource(R.string.notes_app_logseq_database)
            NotesAppProblemKind.NoEditorAtAll -> stringResource(R.string.no_app_opens_notes)
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error
    )
}
