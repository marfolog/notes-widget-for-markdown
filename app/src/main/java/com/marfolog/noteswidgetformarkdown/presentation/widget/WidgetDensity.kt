package com.marfolog.noteswidgetformarkdown.presentation.widget

enum class WidgetDensity {
    Normal,
    CompactTitle,
    CompactPreview;

    val isCompact: Boolean get() = this != Normal

    companion object {
        const val COMPACT_BELOW_DP = 125f
        const val PREVIEW_FROM_DP = 80f

        fun of(heightDp: Float): WidgetDensity = when {
            heightDp >= COMPACT_BELOW_DP -> Normal
            heightDp >= PREVIEW_FROM_DP -> CompactPreview
            else -> CompactTitle
        }
    }
}
