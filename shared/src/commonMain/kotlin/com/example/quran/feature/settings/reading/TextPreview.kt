package com.example.quran.feature.settings.reading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The words a preview is set in: the Arabic of the first ayah in the script the reader chose and, when a translation is chosen, its line for the same ayah, both exactly as imported
 * (the app never writes Quran text of its own, see the Quran text boundary), and the name of the place, the metadata source's own words.
 */
class TextSample(val arabic: String, val translation: String?, val reference: String)

/**
 * The reader's choices as they stand, shown on the paper with a hairline under them and no box: the Arabic in the reader's face and size, the translation in the face and size it is
 * read in ([translationStyle]), and where the ayah is from. It sits over the controls of the text size and changes the moment a control does, because it draws with the same
 * typography as the reader. A screen reader skips it, the words are only there to be looked at.
 */
@Composable
fun TextPreview(sample: TextSample, translationStyle: TextStyle, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Spacing.l).clearAndSetSemantics { },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            QuranText(sample.arabic, typography.arabic, textAlign = TextAlign.Center)
            if (sample.translation != null) QuranText(sample.translation, translationStyle, color = colors.textSecondary, textAlign = TextAlign.Center)
            QuranText(sample.reference, typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
        HairlineDivider()
    }
}
