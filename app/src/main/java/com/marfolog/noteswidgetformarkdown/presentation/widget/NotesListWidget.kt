package com.marfolog.noteswidgetformarkdown.presentation.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.domain.model.CardAppearances
import com.marfolog.noteswidgetformarkdown.domain.model.NoteCardAppearance
import com.marfolog.noteswidgetformarkdown.presentation.setup.SetupActivity
import com.marfolog.noteswidgetformarkdown.ui.theme.WidgetPalette
import com.marfolog.noteswidgetformarkdown.util.UsageEvent
import com.marfolog.noteswidgetformarkdown.domain.model.NoteSummary

/**
 * The compact flavour: one note name per line, in the same colour the card widget uses.
 * Same data, actions and git chip as the card widget — only denser, so more notes fit.
 */
class NotesListWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val startedAt = System.currentTimeMillis()
        val backgroundPercent = WidgetBackground.percent(context)
        val widgetColors = WidgetPalette.colors(WidgetBackground.color(context))

        // Same cache both flavours share — see WidgetDataCache. Seeding from it means a refresh
        // shows what was already there while it reloads, instead of going blank every time.
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            var data by remember { mutableStateOf(WidgetDataCache.last(appWidgetId)) }
            var isLoading by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                val fresh = loadWidgetData(context, appWidgetId)
                WidgetDataCache.put(appWidgetId, fresh)
                data = fresh
                isLoading = false
            }
            WidgetColorTheme(widgetColors, data?.widgetFolder ?: WidgetFolderContext(appWidgetId, false)) {
                val current = data
                if (current == null && currentDensity().isCompact) {
                    CompactRoot(backgroundPercent) { CompactLoading() }
                } else if (current == null) {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .background(widgetBackground(backgroundPercent))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ChromeColors.progress)
                    }
                } else if (currentDensity().isCompact) {
                    CompactRoot(backgroundPercent) {
                        val first = (current.state as? WidgetState.Success)?.notes?.firstOrNull()
                        if (first == null) {
                            CompactStatus(current.state, backgroundPercent)
                        } else {
                            CompactNoteName(
                                first,
                                current.vaultName,
                                noteFolderPathFor(first, current.noteFolderPath, current.extraNoteFolders),
                                current.cardAppearances.of(first.fileUri)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .background(widgetBackground(backgroundPercent))
                            .padding(12.dp)
                    ) {
                        ConfiguredScaffold(current.vaultName, current.noteFolderPath, current.bottomBarChip, backgroundPercent, isLoading, current.showAddButtons) {
                            when (val state = current.state) {
                                is WidgetState.Success -> NoteNameList(
                                    notes = state.notes,
                                    moreCount = state.moreCount,
                                    vaultName = current.vaultName,
                                    noteFolderPath = current.noteFolderPath,
                                    cardAppearances = current.cardAppearances,
                                    extraNoteFolders = current.extraNoteFolders
                                )
                                else -> StatusMessage(state, backgroundPercent)
                            }
                        }
                    }
                }
            }
        }
        Log.d(TAG, "Rendered list widget in ${System.currentTimeMillis() - startedAt}ms")
    }

    companion object {
        private const val TAG = "NotesListWidget"

        suspend fun updateAll(context: Context) {
            val manager = GlanceAppWidgetManager(context)
            manager.getGlanceIds(NotesListWidget::class.java).forEach { id ->
                forceFreshGlanceSession(context, manager, id)
                NotesListWidget().update(context, id)
            }
        }
    }
}

@Composable
private fun NoteNameList(
    notes: List<NoteSummary>,
    moreCount: Int,
    vaultName: String?,
    noteFolderPath: String?,
    cardAppearances: CardAppearances,
    extraNoteFolders: Map<String, String>
) {
    LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
        items(notes, itemId = { note ->
            val appearance = cardAppearances.of(note.fileUri)
            "${note.id}:${appearance.color.storageValue}:${appearance.customColorHex.orEmpty()}"
                .hashCode()
                .toLong()
        }) { note ->
            Column(modifier = GlanceModifier.fillMaxWidth()) {
                NoteNameRow(
                    note = note,
                    vaultName = vaultName,
                    noteFolderPath = noteFolderPathFor(note, noteFolderPath, extraNoteFolders),
                    appearance = cardAppearances.of(note.fileUri)
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
            }
        }
        if (moreCount > 0) item(itemId = MORE_NOTES_ITEM_ID) { MoreNotesRow(moreCount) }
    }
}

@Composable
private fun NoteNameRow(
    note: NoteSummary,
    vaultName: String?,
    noteFolderPath: String?,
    appearance: NoteCardAppearance
) {
    val openIntent = widgetNoteOpenIntent(LocalContext.current, note, vaultName, noteFolderPath)

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(12.dp)
            .background(appearance.backgroundColor())
            .clickable(actionStartActivity(openIntent))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = note.title,
            style = TextStyle(
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = appearance.contentColor()
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
    }
}

@Composable
private fun StatusMessage(state: WidgetState, backgroundPercent: Int) {
    val context = LocalContext.current
    val opensSettings = (state as? WidgetState.Empty)?.hint?.opensSettings == true
    val tap = if (opensSettings) {
        GlanceModifier.clickable(actionStartActivity(fixFolderIntent()))
    } else {
        GlanceModifier
    }
    Box(
        // The refresh and settings buttons sit over the right edge; a longer message must stop short of them.
        modifier = GlanceModifier.fillMaxSize().padding(end = 40.dp).then(tap),
        contentAlignment = Alignment.Center
    ) {
        WidgetSurface(backgroundPercent, cornerRadius = 12.dp, horizontalPadding = 12.dp, verticalPadding = 8.dp) {
            Text(
                text = widgetStatusMessage(context, state),
                style = TextStyle(fontSize = 13.sp, color = ChromeColors.content)
            )
        }
    }
}
