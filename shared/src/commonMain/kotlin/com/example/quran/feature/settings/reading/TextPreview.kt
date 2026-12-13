package com.example.quran.feature.settings.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isWideScreen
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.design.typography.translationStyle
import com.example.quran.core.settings.ReaderLayout
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.shownTranslationIds
import com.example.quran.core.design.theme.QuranTheme

/**
 * The words a preview is set in: the Arabic of the first ayah in the script the reader chose and, when a translation is chosen, its line for the same ayah, both exactly as imported
 * (the app never writes Quran text of its own, see the Quran text boundary), and the name of the place, the metadata source's own words.
 */
class TextSample(val arabic: String, val translation: String?, val reference: String)

/** Text always previews both sizes. Layout follows the reader, including its narrow-screen arrangement. */
@Composable
fun TextPreview(sample: TextSample, settings: ReadingSettings, layout: ReaderLayout = ReaderLayout.Stacked) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val translation = sample.translation
    if (!layout.showsArabic && translation == null) return
    val face = translationFace(settings.shownTranslationIds.firstOrNull(), settings.translationFont)
    val style = translationStyle(face, settings.translationSize, settings.lineSpacing)
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Spacing.l).clearAndSetSemantics { },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            if (layout == ReaderLayout.SideBySide && isWideScreen() && translation != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    QuranText(sample.arabic, typography.arabic, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    QuranText(translation, style, modifier = Modifier.weight(1f), color = colors.textSecondary, textAlign = TextAlign.Center)
                }
            } else {
                if (layout.showsArabic) QuranText(sample.arabic, typography.arabic, textAlign = TextAlign.Center)
                if (layout.showsTranslation && translation != null) QuranText(translation, style, color = colors.textSecondary, textAlign = TextAlign.Center)
            }
            QuranText(sample.reference, typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
        HairlineDivider()
    }
}
