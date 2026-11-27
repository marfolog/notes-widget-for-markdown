package com.marfolog.noteswidgetformarkdown.presentation.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetDensityTest {
    @Test fun oneRowShowsOnlyTheTitle() = assertEquals(WidgetDensity.CompactTitle, WidgetDensity.of(40f))

    @Test fun justBelowPreviewThresholdStaysTitleOnly() = assertEquals(WidgetDensity.CompactTitle, WidgetDensity.of(71.9f))

    @Test fun previewAppearsFromThreshold() = assertEquals(WidgetDensity.CompactPreview, WidgetDensity.of(72f))

    @Test fun justBelowNormalStaysCompact() = assertEquals(WidgetDensity.CompactPreview, WidgetDensity.of(99.9f))

    @Test fun declaredMinimumHeightIsNormal() = assertEquals(WidgetDensity.Normal, WidgetDensity.of(110f))

    @Test fun compactFlag() {
        assertTrue(WidgetDensity.CompactTitle.isCompact)
        assertTrue(WidgetDensity.CompactPreview.isCompact)
        assertFalse(WidgetDensity.Normal.isCompact)
    }
}
