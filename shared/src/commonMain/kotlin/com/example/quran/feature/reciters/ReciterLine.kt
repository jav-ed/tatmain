package com.example.quran.feature.reciters

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.text.noWidow
import com.example.quran.core.design.theme.QuranTheme

// A line under a name. A source writes the riwaya and the style with a dash between them ("Rewayat Hafs A'n Assem - Murattal"): each is a line of its own, where the dash would have ended a line.
// Each line is set with no word alone at its end, so "860.4 MB" is not cut in two on a narrow phone. A screen reader and a test see the line as it was made.
@Composable
internal fun ReciterLine(text: String, color: Color, centered: Boolean = false) {
    Box(Modifier.clearAndSetSemantics { this.text = AnnotatedString(text) }) {
        QuranText(text.split(" - ").joinToString("\n") { noWidow(it) }, QuranTheme.typography.caption, color = color, textAlign = if (centered) TextAlign.Center else TextAlign.Unspecified)
    }
}
