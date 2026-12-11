package com.example.quran.feature.reader.ayah

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** The translations of an ayah one under the other, each with its name above it when there are several. The reader and the player sheet draw them alike. */
@Composable
internal fun TranslationLines(translations: List<TranslationLine>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        translations.forEach { line ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                line.name?.let { QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.ornamentText) }
                TranslationText(line)
            }
        }
    }
}

/**
 * The translation text, or the status that stands in for it. The text direction follows the content, so
 * an Urdu or Persian translation reads right to left while an English one reads left to right.
 */
@Composable
private fun TranslationText(line: TranslationLine, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    when (val translation = line.slot) {
        is TranslationSlot.Text -> TranslationLineText(
            raw = translation.text,
            style = line.style.copy(textDirection = TextDirection.Content),
            modifier = modifier,
            color = colors.textSecondary,
            textAlign = TextAlign.Start,
        )
        TranslationSlot.Loading -> QuranText("Loading the translation…", typography.caption, modifier, colors.textSecondary)
        TranslationSlot.NoneChosen -> QuranText("No translation chosen", typography.caption, modifier, colors.textSecondary)
    }
}
