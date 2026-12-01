package com.marfolog.noteswidgetformarkdown.domain.model

/**
 * The folder a read was asked for no longer exists (deleted, renamed or its storage is gone).
 *
 * A type of its own so the widget can tell this from any other failure by what it is, not by what
 * its message says, and lead a tap to the place where the folder can be chosen again.
 */
class FolderNotFoundException(message: String) : IllegalStateException(message)
