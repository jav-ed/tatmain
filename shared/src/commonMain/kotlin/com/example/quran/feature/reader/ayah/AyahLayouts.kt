package com.example.quran.feature.reader.ayah

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.StarBadge
import com.example.quran.core.design.components.text.NoticeLink
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.feature.reader.ayah.translation.TranslationLine
import com.example.quran.feature.reader.ayah.translation.TranslationLines

// The parts of an ayah that every view of one sets the same way, kept once: the reader's rows ([AyahRow]) build their layouts from the first two (and add side by side, the washes and the marks), the player
// sheet and the cards of the duas set a whole ayah with the third. A change to how an ayah is laid out is made here.

/** Arabic is always laid out right to left, whatever the interface language is. */
@Composable
internal fun ArabicBlock(
    arabic: String,
    ayah: Int,
    saved: Boolean,
    digits: NumberDigits,
    modifier: Modifier = Modifier,
    style: TextStyle = QuranTheme.typography.arabic,
    color: Color = QuranTheme.colors.text,
    light: WordLight? = null,
    align: TextAlign = TextAlign.Start,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ArabicAyahText(text = arabic, number = ayah, saved = saved, digits = digits, modifier = modifier.fillMaxWidth(), style = style, color = color, light = light, align = align)
    }
}

/** A translation on its own, with a small number in front so the reader keeps their place. */
@Composable
internal fun TranslationBlock(ayah: Int, saved: Boolean, translations: List<TranslationLine>, modifier: Modifier = Modifier, notice: NoticeLink? = null) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.Top) {
        StarBadge(
            number = ayah.toString(),
            size = NUMBER_STAR,
            textStyle = QuranTheme.typography.caption,
            fill = if (saved) QuranTheme.colors.ornament.copy(alpha = SAVED_FILL_ALPHA) else Color.Unspecified,
        )
        TranslationLines(translations, Modifier.weight(1f), notice = notice)
    }
}

/**
 * An ayah in one column, as [layout] asks: only the Arabic, only the translations (with the number of the ayah in front), or the Arabic with the translations under it. Side by side needs the width of a wide
 * screen, which a sheet or a card on a phone does not have, so it is stacked there, as the reader stacks it on a narrow screen. The parts are added to the column of the caller, which sets the air between them.
 */
@Composable
internal fun ColumnScope.AyahInColumn(
    layout: ReaderLayout,
    ayah: Int,
    arabic: String,
    translations: List<TranslationLine>,
    digits: NumberDigits,
    saved: Boolean,
    arabicStyle: TextStyle = QuranTheme.typography.arabic,
    arabicColor: Color = QuranTheme.colors.text,
) {
    when (layout) {
        ReaderLayout.ArabicOnly -> ArabicBlock(arabic, ayah, saved, digits, style = arabicStyle, color = arabicColor)
        ReaderLayout.TranslationOnly -> TranslationBlock(ayah, saved, translations)
        ReaderLayout.Stacked, ReaderLayout.SideBySide -> {
            ArabicBlock(arabic, ayah, saved, digits, style = arabicStyle, color = arabicColor)
            TranslationLines(translations)
        }
    }
}

// The star with the number in front of a translation that stands without the Arabic, and how much of its gold fills it for a saved ayah.
private val NUMBER_STAR = 34.dp
private const val SAVED_FILL_ALPHA = 0.30f
