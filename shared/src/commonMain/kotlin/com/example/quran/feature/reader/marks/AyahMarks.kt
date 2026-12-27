package com.example.quran.feature.reader.marks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.Sajdah

/**
 * The strip before an ayah where a page, juz, hizb quarter, manzil or ruku begins: a line, the words in the ornament
 * colour and a line (feature R10). It is our own label beside the text. A touch on it does nothing.
 */
@Composable
fun BoundaryStrip(label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        StripLine(Modifier.weight(1f))
        QuranText(label, QuranTheme.typography.caption, color = QuranTheme.colors.ornamentText)
        StripLine(Modifier.weight(1f))
    }
}

// A whole density-independent pixel thick, so it is seen on the paper colour: the hairline between ayat is meant to be faint, this one is a landmark.
@Composable
private fun StripLine(modifier: Modifier) {
    Box(modifier.height(HAIRLINE).background(QuranTheme.colors.ornament.copy(alpha = 0.5f)))
}

/** The small note under an ayah where a prostration is made, saying whether it is recommended or obligatory. */
@Composable
fun SajdahNote(sajdah: Sajdah, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    QuranText(
        text = SharedPlacesText.prostrationKind(if (sajdah.obligatory) SharedPlacesText.obligatory else SharedPlacesText.recommended),
        style = QuranTheme.typography.caption,
        color = colors.ornamentText,
        modifier = modifier
            .padding(start = Spacing.l, bottom = Spacing.m)
            .border(HAIRLINE, colors.ornament.copy(alpha = 0.6f), RoundedCornerShape(50))
            .padding(horizontal = Spacing.m, vertical = 3.dp),
    )
}
