package com.marfolog.noteswidgetformarkdown.presentation.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.marfolog.noteswidgetformarkdown.R

/** Stable id of the [MoreNotesRow] item; note ids are hashes, so a fixed odd value will not clash in practice. */
internal const val MORE_NOTES_ITEM_ID = Long.MIN_VALUE + 1

/** The last line of a widget that left [count] notes out, so the list does not look complete. */
@Composable
internal fun MoreNotesRow(count: Int) {
    Text(
        text = LocalContext.current.resources.getQuantityString(R.plurals.widget_more_notes, count, count),
        style = TextStyle(
            fontSize = 12.sp,
            color = GlanceTheme.colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        ),
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 8.dp)
    )
}
