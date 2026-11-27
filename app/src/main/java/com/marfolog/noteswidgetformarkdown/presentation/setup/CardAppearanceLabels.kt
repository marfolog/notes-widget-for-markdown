package com.marfolog.noteswidgetformarkdown.presentation.setup

import androidx.annotation.StringRes
import com.marfolog.noteswidgetformarkdown.R
import com.marfolog.noteswidgetformarkdown.domain.model.NoteCardColor
import com.marfolog.noteswidgetformarkdown.domain.model.NoteCardSize
import com.marfolog.noteswidgetformarkdown.domain.model.NoteCardTextSize

@StringRes
internal fun NoteCardSize.labelRes(): Int = when (this) {
    NoteCardSize.Compact -> R.string.card_size_compact
    NoteCardSize.Medium -> R.string.card_size_medium
    NoteCardSize.Large -> R.string.card_size_large
    NoteCardSize.ExtraLarge -> R.string.card_size_xl
}

@StringRes
internal fun NoteCardTextSize.labelRes(): Int = when (this) {
    NoteCardTextSize.Default -> R.string.card_text_default
    NoteCardTextSize.Large -> R.string.card_text_large
    NoteCardTextSize.ExtraLarge -> R.string.card_text_extra
}

@StringRes
internal fun NoteCardColor.labelRes(): Int = when (this) {
    NoteCardColor.Default -> R.string.card_color_default
    NoteCardColor.Rose -> R.string.card_color_rose
    NoteCardColor.Red -> R.string.card_color_red
    NoteCardColor.Amber -> R.string.card_color_amber
    NoteCardColor.Orange -> R.string.card_color_orange
    NoteCardColor.Mint -> R.string.card_color_mint
    NoteCardColor.Green -> R.string.card_color_green
    NoteCardColor.Sky -> R.string.card_color_sky
    NoteCardColor.Blue -> R.string.card_color_blue
    NoteCardColor.Lavender -> R.string.card_color_lavender
    NoteCardColor.Custom -> R.string.card_color_custom
}
