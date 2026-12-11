package com.example.quran.core.design.marks.quran

import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.READING_NAME

// "Arabic (Quran)" is shown as "Arabic" and the Quran mark (Project_Manag/Docs/Design/quran_Mark.md). The mark replaces the bracket, and the text a screen reader and a test see is still the whole name.
private val NAME_WORD = READING_NAME.substringBefore(" (")
private val NAME_BRACKET = READING_NAME.substring(NAME_WORD.length + 1)
private const val MARK_ID = "quranMark"

// A line may break after the mark, so a full stop right behind it would stand alone at the start of the next line. A word joiner (zero width, never shown) holds punctuation to the mark; it is put in
// only where the text goes on with punctuation, so every other sentence reads as it was written.
private const val WORD_JOINER = "\u2060"
private const val CLOSING_MARKS = ".,;:!?)"

// The mark follows the size of the text it stands in (em, so a larger system text size makes it larger too). In a line of words it is a sign, not the 32 dp picture of a row: 1.25 em tall is the
// most a line holds without growing.
private const val MARK_HEIGHT_EM = 1.25f
private const val MARK_WIDTH_EM = MARK_HEIGHT_EM * 54.0f / 80.0f

/**
 * The same as [QuranText], and where the words name the reading pack ([READING_NAME]) it is drawn as "Arabic" with the Quran mark in the line, after the word, as the owner asked (2026-11-02).
 * Words that do not name the pack are drawn as they are, so one call serves every sentence of the loader. The mark is part of the text for wrapping, so a long sentence wraps around it.
 */
@Composable
fun ReadingNameText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = QuranTheme.colors.text,
    textAlign: TextAlign = TextAlign.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
) {
    if (READING_NAME !in text) {
        QuranText(text, style, modifier, color, textAlign, maxLines)
        return
    }
    val marked = remember(text) {
        buildAnnotatedString {
            val pieces = text.split(READING_NAME)
            pieces.forEachIndexed { index, piece ->
                append(piece)
                if (index < pieces.lastIndex) {
                    append("$NAME_WORD ")
                    appendInlineContent(MARK_ID, alternateText = NAME_BRACKET)
                    if (pieces[index + 1].firstOrNull()?.let { it in CLOSING_MARKS } == true) append(WORD_JOINER)
                }
            }
        }
    }
    val mark = remember {
        mapOf(MARK_ID to InlineTextContent(Placeholder(MARK_WIDTH_EM.em, MARK_HEIGHT_EM.em, PlaceholderVerticalAlign.TextCenter)) { QuranMarkFilling() })
    }
    QuranText(marked, style, modifier, color, textAlign, maxLines, inlineContent = mark)
}
