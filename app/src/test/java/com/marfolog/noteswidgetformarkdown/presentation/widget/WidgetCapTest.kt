package com.marfolog.noteswidgetformarkdown.presentation.widget

import com.marfolog.noteswidgetformarkdown.domain.model.NoteSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetCapTest {

    private fun notes(count: Int, extras: Set<Int> = emptySet()) = List(count) {
        NoteSummary(
            id = "$it", title = "t$it", preview = "", lastModified = 0L, fileUri = "u$it", fileName = "$it.md",
            isExtra = it in extras
        )
    }

    @Test
    fun `fewer notes than the cap are all shown`() {
        val state = cappedForWidget(notes(3), max = 5)
        assertEquals(3, state.notes.size)
        assertEquals(0, state.moreCount)
    }

    @Test
    fun `exactly the cap leaves nothing out`() {
        val state = cappedForWidget(notes(5), max = 5)
        assertEquals(5, state.notes.size)
        assertEquals(0, state.moreCount)
    }

    @Test
    fun `beyond the cap the first notes stay and the rest are counted`() {
        val state = cappedForWidget(notes(8), max = 5)
        assertEquals(notes(5), state.notes)
        assertEquals(3, state.moreCount)
    }

    @Test
    fun `the default cap is the widget maximum`() {
        val state = cappedForWidget(notes(MAX_WIDGET_NOTES + 7))
        assertEquals(MAX_WIDGET_NOTES, state.notes.size)
        assertEquals(7, state.moreCount)
    }

    @Test
    fun `extras past the cap are kept and only folder notes are cut`() {
        val all = notes(8, extras = setOf(6, 7))
        val state = cappedForWidget(all, max = 5)
        assertEquals(listOf(0, 1, 2, 6, 7).map { all[it] }, state.notes)
        assertEquals(3, state.moreCount)
    }

    @Test
    fun `the order of the list is kept with extras in between`() {
        val all = notes(8, extras = setOf(1, 6))
        val state = cappedForWidget(all, max = 5)
        assertEquals(listOf(0, 1, 2, 3, 6).map { all[it] }, state.notes)
        assertEquals(3, state.moreCount)
    }

    @Test
    fun `more extras than the cap are all kept and no folder note is`() {
        val all = notes(6, extras = setOf(2, 3, 4, 5))
        val state = cappedForWidget(all, max = 3)
        assertEquals(listOf(2, 3, 4, 5).map { all[it] }, state.notes)
        assertEquals(2, state.moreCount)
    }
}
