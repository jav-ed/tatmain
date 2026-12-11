package com.example.quran.core.design.components.text

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

/**
 * A sentence of ours set so it breaks well: it never ends with one word alone on its last line (the du'a of a thanks, the name of a translator in an
 * ask), and "Ar-Rahman" is never split at its hyphen. Compose on the desktop does not balance lines, so the glue is in the text itself. The text a
 * screen reader and a test see is the sentence as it was made (`thanksWords`, `askWords`), the glue is only in what is drawn. At the larger text sizes ([isLargeText]) the glue is left out, see
 * [NameText]. Never for the Quran.
 */
@Composable
fun NoWidowText(text: String, style: TextStyle, modifier: Modifier = Modifier, textAlign: TextAlign = TextAlign.Unspecified, color: Color = QuranTheme.colors.text) {
    Box(modifier.clearAndSetSemantics { this.text = AnnotatedString(text) }) {
        QuranText(if (isLargeText()) text else noWidow(text), style, color = color, textAlign = textAlign)
    }
}

/** The last two words joined by a no-break space (no widow), and the name of Allah's mercy joined by a no-break hyphen. */
internal fun noWidow(text: String): String {
    val hyphenGlued = text.replace("Ar-Rahman", "Ar‑Rahman")
    val lastSpace = hyphenGlued.lastIndexOf(' ')
    return if (lastSpace < 0) hyphenGlued else hyphenGlued.substring(0, lastSpace) + ' ' + hyphenGlued.substring(lastSpace + 1)
}
