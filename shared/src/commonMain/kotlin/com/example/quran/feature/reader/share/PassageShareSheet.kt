package com.example.quran.feature.reader.share

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderShareText
import com.example.quran.core.language.words.SharedPagesText

/** Choose the range's format without adding another action to the existing six-action range bar. */
@Composable
fun PassageShareSheet(place: String, onText: (() -> Unit)?, onImage: () -> Unit, onClose: () -> Unit) {
    val typography = QuranTheme.typography
    SheetSurface {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                QuranText(ReaderShareText.title, typography.title)
                QuranText(place, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = QuranTheme.colors.textSecondary)
            }
            IconSymbolButton(LucideIcons.X, SharedPagesText.close, onClose)
        }
        if (onText != null) MenuRow(ReaderShareText.asText, ReaderShareText.asTextAbout, onText)
        MenuRow(ReaderShareText.asImage, ReaderShareText.asImageAbout, onImage)
    }
}
