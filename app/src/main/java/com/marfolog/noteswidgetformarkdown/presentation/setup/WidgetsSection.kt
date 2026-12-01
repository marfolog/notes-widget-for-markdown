package com.marfolog.noteswidgetformarkdown.presentation.setup

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.data.preferences.WidgetFolders
import com.marfolog.noteswidgetformarkdown.presentation.onboarding.folderName
import com.marfolog.noteswidgetformarkdown.presentation.widget.WidgetInventory
import com.marfolog.noteswidgetformarkdown.presentation.widget.OwnFolderProblem
import com.marfolog.noteswidgetformarkdown.presentation.widget.ownFolderProblem
import com.marfolog.noteswidgetformarkdown.presentation.widget.widgetRowText
import com.marfolog.noteswidgetformarkdown.presentation.widget.widgetTitle

@StringRes
private fun folderProblemRes(problem: OwnFolderProblem): Int = when (problem) {
    OwnFolderProblem.NoAccess -> R.string.widgets_folder_no_access
    OwnFolderProblem.Missing -> R.string.widgets_folder_missing
}

/** One placed widget in the list: [text] reads "Note cards · Work". */
internal data class WidgetRowUi(val appWidgetId: Int, val text: String)

private fun kindNameOf(context: Context, kind: WidgetInventory.Kind): String =
    context.getString(if (kind == WidgetInventory.Kind.Cards) R.string.widget_kind_cards else R.string.widget_kind_list)

/** "Note cards" or "Note cards 2", as in the list in settings; null for a widget that is not placed. */
internal fun widgetTitleOf(context: Context, appWidgetId: Int): String? {
    val placed = WidgetInventory.placed(context)
    val widget = placed.firstOrNull { it.appWidgetId == appWidgetId } ?: return null
    val ofKind = placed.filter { it.kind == widget.kind }
    return widgetTitle(kindNameOf(context, widget.kind), ofKind.indexOf(widget), ofKind.size)
}

/**
 * The rows for the widgets on the home screen, cards first; empty when there are none. With
 * [checkFolders] each own folder is also looked at for a problem, which asks the storage provider:
 * off the main thread only.
 */
internal fun widgetRows(context: Context, checkFolders: Boolean = true): List<WidgetRowUi> {
    val placed = WidgetInventory.placed(context)
    val folders = WidgetFolders(context)
    val sameAsApp = context.getString(R.string.widgets_same_as_app)
    return placed.map { widget ->
        val ofKind = placed.filter { it.kind == widget.kind }
        val own = folders.folderOf(widget.appWidgetId)
        val problem = if (checkFolders && own != null) ownFolderProblem(context, own) else null
        WidgetRowUi(
            appWidgetId = widget.appWidgetId,
            text = widgetRowText(
                kindName = kindNameOf(context, widget.kind),
                indexOfKind = ofKind.indexOf(widget),
                countOfKind = ofKind.size,
                folderName = own?.let { folderName(context, it) },
                sameAsApp = sameAsApp,
                problem = problem?.let { context.getString(folderProblemRes(it)) }
            )
        )
    }
}

/** The widgets that are placed, each with the folder it shows and a way to change it. Nothing when none is placed. */
@Composable
internal fun WidgetsSection(rows: List<WidgetRowUi>, onChange: (Int) -> Unit) {
    if (rows.isEmpty()) return
    Column {
        Text(
            text = stringResource(R.string.widgets_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.widgets_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onChange(row.appWidgetId) }) {
                    Text(stringResource(R.string.widgets_change), maxLines = 1)
                }
            }
        }
    }
}
