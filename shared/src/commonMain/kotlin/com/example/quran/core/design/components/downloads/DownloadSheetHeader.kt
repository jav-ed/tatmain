package com.example.quran.core.design.components.downloads

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedPagesText

/**
 * The name of the pack (or of the reciter) with what it is under it, and the cross that closes the sheet: the one way out that every phase has. It stands at the top of the
 * [com.example.quran.core.design.components.pages.SheetSurface] of the sheet of a pack and of the ask before a whole recitation.
 */
@Composable
internal fun DownloadSheetHeader(title: String, caption: String, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            NameText(title, QuranTheme.typography.title)
            QuranText(caption, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
        }
        IconSymbolButton(LucideIcons.X, SharedPagesText.close, onClose)
    }
}
