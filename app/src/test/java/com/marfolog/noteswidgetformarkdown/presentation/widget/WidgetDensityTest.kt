package com.marfolog.noteswidgetformarkdown.presentation.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetDensityTest {
    @Test fun oneRowShowsOnlyTheTitle() = assertEquals(WidgetDensity.CompactTitle, WidgetDensity.of(40f))

    @Test fun justBelowPreviewThresholdStaysTitleOnly() = assertEquals(WidgetDensity.CompactTitle, WidgetDensity.of(79.9f))

    @Test fun previewAppearsFromThreshold() = assertEquals(WidgetDensity.CompactPreview, WidgetDensity.of(80f))

    @Test fun justBelowNormalStaysCompact() = assertEquals(WidgetDensity.CompactPreview, WidgetDensity.of(124.9f))

    @Test fun twoRowsAreNormal() = assertEquals(WidgetDensity.Normal, WidgetDensity.of(130f))

    @Test fun oneLauncherRowIsCompactWithPreview() = assertEquals(WidgetDensity.CompactPreview, WidgetDensity.of(105f))

    @Test fun belowPreviewIsTitleOnly() = assertEquals(WidgetDensity.CompactTitle, WidgetDensity.of(79f))

    @Test fun compactFlag() {
        assertTrue(WidgetDensity.CompactTitle.isCompact)
        assertTrue(WidgetDensity.CompactPreview.isCompact)
        assertFalse(WidgetDensity.Normal.isCompact)
    }
}
