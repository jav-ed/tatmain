package com.example.quran.feature.reader.ayah.translation

import androidx.compose.ui.text.style.LineBreak
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.text.MistakeNotice
import com.example.quran.core.design.components.text.NoticeLink
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.feature.reader.ayah.explanations.ExplainedTranslation

/** The translations of an ayah one under the other, each with its name above it when there are several. The reader and the player sheet draw them alike. [notice] opens the explanation of a known mistake, where the view has one. */
@Composable
internal fun TranslationLines(translations: List<TranslationLine>, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, notice: NoticeLink? = null) {
    val side = if (align == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.m), horizontalAlignment = side) {
        translations.forEach { line ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs), horizontalAlignment = side) {
                line.name?.let { QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.ornamentText) }
                (line.slot as? TranslationSlot.Text)?.mistake?.let { MistakeNotice(it, notice) }
                TranslationText(line, align)
            }
        }
    }
}

/**
 * The translation text, or the status that stands in for it. The text direction follows the content, so
 * an Urdu or Persian translation reads right to left while an English one reads left to right.
 */
@Composable
private fun TranslationText(line: TranslationLine, align: TextAlign, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    when (val translation = line.slot) {
        is TranslationSlot.Text -> if (translation.explanations.isNotEmpty()) ExplainedTranslation(
            translation.text, translation.explanations, line.explanationsOpen, line.openAtFirst, line.style.copy(textDirection = TextDirection.Content), colors.textSecondary, modifier,
        ) else TranslationLineText(
            raw = translation.text,
            // Alone in the middle, the lines are made about equal, so no single word is left on the last one.
            style = line.style.copy(textDirection = TextDirection.Content, lineBreak = if (align == TextAlign.Center) LineBreak.Heading else line.style.lineBreak),
            modifier = modifier,
            color = colors.textSecondary,
            textAlign = align,
        )
        TranslationSlot.Loading -> QuranText(ReaderPageText.loadingTranslation, typography.caption, modifier, colors.textSecondary)
        TranslationSlot.NoneChosen -> QuranText(ReaderPageText.noTranslation, typography.caption, modifier, colors.textSecondary)
    }
}
