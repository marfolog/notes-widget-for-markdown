package com.marfolog.noteswidgetformarkdown.presentation.widget

import org.junit.Assert.assertTrue
import org.junit.Test

class MoreNotesRowTest {
    @Test fun itemIdCannotClashWithNoteIds() = assertTrue(MORE_NOTES_ITEM_ID > Int.MAX_VALUE)

    @Test fun itemIdStaysOutOfGlanceReservedRange() = assertTrue(MORE_NOTES_ITEM_ID >= -4611686018427387904L)
}
