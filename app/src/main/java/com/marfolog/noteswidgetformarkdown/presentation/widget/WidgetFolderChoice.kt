package com.marfolog.noteswidgetformarkdown.presentation.widget

import com.marfolog.noteswidgetformarkdown.data.preferences.ownFolderToStore
import com.marfolog.noteswidgetformarkdown.data.preferences.sameFolder

/** The two answers to "which folder should this widget show?". */
internal enum class FolderChoice { Shared, Own }

/** What the screen opens on: the choice the widget has now. */
internal fun initialChoice(ownFolder: String?): FolderChoice =
    if (ownFolder != null) FolderChoice.Own else FolderChoice.Shared

/**
 * The folder to store for the widget when Done is tapped, null for "same as the app". "Its own
 * folder" with nothing picked yet, or with the app's own folder picked, is the same as the app's:
 * Done is never a dead end and never ties a widget to a folder by accident.
 */
internal fun folderToSave(choice: FolderChoice, picked: String?, appFolder: String?): String? =
    if (choice == FolderChoice.Own && picked != null) ownFolderToStore(picked, appFolder) else null

/** Whether Done changed anything, which decides whether the change is reported and the widget redrawn. */
internal fun folderChanged(before: String?, after: String?): Boolean =
    (before == null) != (after == null) || (before != null && !sameFolder(before, after))

/**
 * Whether leaving the screen with Back still adds the widget. A widget being added on a version where
 * the screen always opens has no choice to make and must still end up on the home screen; for one
 * that is already there, Back simply changes nothing.
 */
internal fun backKeepsWidget(isNewWidget: Boolean): Boolean = isNewWidget

/** The value of the `widget_folder_set` event. */
internal fun folderEventValue(ownFolder: String?): String = if (ownFolder != null) "own" else "shared"

/**
 * What a widget is called in the list and on its own folder screen: "Note cards", or "Note cards 2"
 * when there are several of the kind. A number tells two widgets of one kind apart, since two
 * rows reading alike would leave no way to know which one "Change" belongs to.
 */
internal fun widgetTitle(kindName: String, indexOfKind: Int, countOfKind: Int): String =
    if (countOfKind > 1) "$kindName ${indexOfKind + 1}" else kindName

/**
 * One row of the widget list in settings: "Note cards · Work", with [problem] ("folder not found")
 * added when the widget's own folder cannot be read, so the list says so before the widget does.
 */
internal fun widgetRowText(
    kindName: String,
    indexOfKind: Int,
    countOfKind: Int,
    folderName: String?,
    sameAsApp: String,
    problem: String? = null
): String = listOfNotNull(widgetTitle(kindName, indexOfKind, countOfKind), folderName ?: sameAsApp, problem).joinToString(" · ")
