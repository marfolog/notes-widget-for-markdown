package com.marfolog.noteswidgetformarkdown.presentation.setup

import com.marfolog.noteswidgetformarkdown.domain.model.NoteCardColor
import com.marfolog.noteswidgetformarkdown.domain.model.NoteCardSize
import com.marfolog.noteswidgetformarkdown.domain.model.NoteCardTextSize
import org.junit.Assert.assertEquals
import org.junit.Test

class CardAppearanceLabelsTest {
    @Test fun everySizeHasItsOwnLabel() =
        assertEquals(NoteCardSize.entries.size, NoteCardSize.entries.map { it.labelRes() }.toSet().size)

    @Test fun everyTextSizeHasItsOwnLabel() =
        assertEquals(NoteCardTextSize.entries.size, NoteCardTextSize.entries.map { it.labelRes() }.toSet().size)

    @Test fun everyColorHasItsOwnLabel() =
        assertEquals(NoteCardColor.entries.size, NoteCardColor.entries.map { it.labelRes() }.toSet().size)

    @Test fun storageValuesStayStable() {
        assertEquals(listOf("compact", "medium", "large", "extra_large"), NoteCardSize.entries.map { it.storageValue })
        assertEquals(listOf("default", "large", "extra_large"), NoteCardTextSize.entries.map { it.storageValue })
        assertEquals(
            listOf("default", "rose", "red", "amber", "orange", "mint", "green", "sky", "blue", "lavender", "custom"),
            NoteCardColor.entries.map { it.storageValue }
        )
    }
}
