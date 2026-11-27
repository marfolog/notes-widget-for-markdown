package com.marfolog.noteswidgetformarkdown.presentation.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.domain.model.NoteCardAppearance
import com.marfolog.noteswidgetformarkdown.domain.model.NoteSummary
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.util.UsageEvent

@Composable
internal fun currentDensity(): WidgetDensity = WidgetDensity.of(LocalSize.current.height.value)

internal fun widgetStatusMessage(context: Context, state: WidgetState): String = when (state) {
    is WidgetState.Uninitialized -> context.getString(R.string.widget_pick_folder_hint)
    is WidgetState.PermissionLost -> context.getString(R.string.widget_permission_lost_short)
    is WidgetState.Empty -> context.getString(emptyMessageRes(state.hint))
    is WidgetState.Error -> state.message
    is WidgetState.Success -> ""
}

private fun WidgetState.opensSettings(): Boolean = when (this) {
    is WidgetState.Uninitialized, is WidgetState.PermissionLost -> true
    is WidgetState.Empty -> hint.opensSettings
    is WidgetState.Error, is WidgetState.Success -> false
}

@Composable
internal fun CompactRoot(backgroundPercent: Int, content: @Composable () -> Unit) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(widgetBackground(backgroundPercent))
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
internal fun CompactLoading() {
    CircularProgressIndicator(modifier = GlanceModifier.size(24.dp), color = ChromeColors.progress)
}

@Composable
internal fun CompactStatus(state: WidgetState, backgroundPercent: Int) {
    val context = LocalContext.current
    val tap = if (state.opensSettings()) {
        GlanceModifier.clickable(actionStartActivity(SetupActivity.intent(context, UsageEvent.FROM_WIDGET)))
    } else {
        GlanceModifier
    }
    Box(modifier = GlanceModifier.fillMaxSize().then(tap), contentAlignment = Alignment.Center) {
        WidgetSurface(backgroundPercent, cornerRadius = 12.dp, horizontalPadding = 12.dp, verticalPadding = 4.dp) {
            Text(
                text = widgetStatusMessage(context, state),
                style = TextStyle(fontSize = 13.sp, color = ChromeColors.content),
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun CompactNoteCard(
    note: NoteSummary,
    vaultName: String?,
    noteFolderPath: String?,
    appearance: NoteCardAppearance,
    density: WidgetDensity
) {
    val openIntent = widgetNoteOpenIntent(LocalContext.current, note, vaultName, noteFolderPath)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(12.dp)
            .background(appearance.backgroundColor())
            .clickable(actionStartActivity(openIntent))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = note.title,
            style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, color = appearance.contentColor()),
            maxLines = 1,
            modifier = GlanceModifier.fillMaxWidth()
        )
        if (density == WidgetDensity.CompactPreview) {
            Text(
                text = note.preview,
                style = TextStyle(fontSize = 12.sp, color = appearance.contentColor()),
                maxLines = 1,
                modifier = GlanceModifier.fillMaxWidth()
            )
        }
    }
}

@Composable
internal fun CompactNoteName(
    note: NoteSummary,
    vaultName: String?,
    noteFolderPath: String?,
    appearance: NoteCardAppearance
) {
    val openIntent = widgetNoteOpenIntent(LocalContext.current, note, vaultName, noteFolderPath)
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(12.dp)
            .background(appearance.backgroundColor())
            .clickable(actionStartActivity(openIntent))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = note.title,
            style = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, color = appearance.contentColor()),
            maxLines = 1,
            modifier = GlanceModifier.fillMaxWidth()
        )
    }
}
