package com.example.quran.core.design.components.pickers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.quran.core.audio.Reciters
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.language.words.PlayerControlsText
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.language.words.SharedPlacesText

/**
 * The reciter in use, with what is known about the chosen recording under it (feature A13): the recitation and style as the source names
 * them, the audio quality and where it comes from. A source that does not name the recitation is told as it is, never filled in.
 * The choice itself is made on the page of the reciters, which every voice has a page on and which says what is on the phone, so a row opens it
 * and the many voices never have to fit in a row of chips. The settings and the quick sheet show this one row; the first-run page shows a plain row without its fine print.
 */
@Composable
fun ReciterPicker(selectedId: String, onOpenReciters: () -> Unit) {
    val selected = Reciters.byId(selectedId)
    MenuRow(PlayerControlsText.reciter, selected.name, onOpenReciters, icon = LucideIcons.MicVocal)
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        QuranText(PlayerRecitersText.style(selected.details.recitation ?: PlayerRecitersText.styleUnknown), typography.caption, color = colors.textSecondary)
        QuranText(PlayerRecitersText.audio(selected.details.bitrate), typography.caption, color = colors.textSecondary)
        QuranText(SharedPlacesText.from(selected.source.displayName), typography.caption, color = colors.textSecondary)
    }
}
