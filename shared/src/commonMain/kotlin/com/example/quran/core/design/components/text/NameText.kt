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
 * A name of ours, or a sentence of ours that holds one, that never breaks after a hyphen inside a word: "Al-Husary" stays whole, so a long name wraps between its words ("Mahmoud Khalil" over "Al-Husary") and not after "Al-".
 * The glue is a word joiner in what is drawn: the interface font has no no-break hyphen (it would be drawn by another font), and a word joiner is invisible and takes no room. With [noWidow] the last two
 * words also stay together, so a sentence or a name of several words does not end on a word alone (what [NoWidowText] does for a text without names). The text a screen reader and a test see is the
 * name as it was made, with or without [noWidow]. At the larger text sizes ([isLargeText]) the glue is left out: a glued piece can be wider than the line and would then break in the middle of a word
 * ("Internationa" over "l"), where a break after the hyphen or between words is the better one. Never for the Quran.
 */
@Composable
fun NameText(name: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = QuranTheme.colors.text, noWidow: Boolean = false, textAlign: TextAlign = TextAlign.Unspecified) {
    Box(modifier.clearAndSetSemantics { text = AnnotatedString(name) }) {
        QuranText(if (isLargeText()) name else drawn(name, noWidow), style, color = color, textAlign = textAlign)
    }
}

// The hyphens are glued last: noWidow makes "Ar-Rahman" one word with a no-break hyphen of its own, which has no plain hyphen left to glue.
private fun drawn(name: String, keepEndTogether: Boolean): String = glueHyphens(if (keepEndTogether) noWidow(name) else name)

/** A word joiner after every hyphen that stands between two letters, so a line cannot end there. A spaced dash ("Hafs - Murattal") is a place to break and is left alone. */
internal fun glueHyphens(name: String): String = buildString {
    for ((index, char) in name.withIndex()) {
        append(char)
        if (char == '-' && index > 0 && index < name.lastIndex && name[index - 1].isLetter() && name[index + 1].isLetter()) append(WORD_JOINER)
    }
}

private const val WORD_JOINER = '⁠'
