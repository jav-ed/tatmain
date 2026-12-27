package com.example.quran.feature.downloads.hub

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.DownloadsPageText

@Composable
internal fun DownloadSourceNote() {
    Row(modifier = Modifier.padding(top = Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        LucideIcon(LucideIcons.Check, QuranTheme.colors.textSecondary, size = IconSize.small)
        QuranText(DownloadsPageText.originals, QuranTheme.typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = QuranTheme.colors.textSecondary)
    }
}
