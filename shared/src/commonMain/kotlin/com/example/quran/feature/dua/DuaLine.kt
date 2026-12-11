package com.example.quran.feature.dua

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.text.glueHyphens
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

/**
 * A line of ours under the name of a dua: where it comes from ("Al-Baqara · ayat 190 to 191", "Sahih Muslim · 1234") or what it holds ("7 passages · 11 ayat"), set so that it breaks well. A part
 * is never cut in two ("ayat 190 to 191" moves down whole), the name of a surah does not break at its hyphen, and the dot never starts a line. The glue is only in what is drawn: a screen reader and a
 * test see the line as [DuaWords] made it, as with [com.example.quran.core.design.components.text.NameText]. At the larger text sizes only the dot keeps its glue, because a glued part can be wider than
 * the line there and would then break in the middle of a word. [topic] stands before the line in the gold of names, for a row that is found among the duas of other topics. Never for the Quran.
 */
@Composable
internal fun DuaLine(
    line: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = QuranTheme.colors.textSecondary,
    textAlign: TextAlign = TextAlign.Unspecified,
    topic: String? = null,
) {
    val gold = QuranTheme.colors.ornamentText
    val drawn = buildAnnotatedString {
        if (topic != null) {
            withStyle(SpanStyle(color = gold)) { append(topic) }
            append(GLUED_DOT)
        }
        append(glued(line, wholeParts = !isLargeText()))
    }
    val spoken = if (topic == null) line else topic + DuaWords.DOT_BETWEEN + line
    Box(modifier.clearAndSetSemantics { text = AnnotatedString(spoken) }) {
        // The text fills the width of the box, so a centred line (the head of a dua) is centred and not left in the corner of a box that is as wide as the page.
        QuranText(drawn, style, Modifier.fillMaxWidth(), color = color, textAlign = textAlign)
    }
}

// The line is cut at the dot that DuaWords puts between its parts. With [wholeParts] each part is glued into one piece; the dot is always glued to the part before it.
private fun glued(line: String, wholeParts: Boolean): String =
    line.split(DuaWords.DOT_BETWEEN).joinToString(GLUED_DOT) { part -> if (wholeParts) glueHyphens(part.replace(' ', NO_BREAK_SPACE)) else part }

private const val NO_BREAK_SPACE = '\u00A0'

// The space before the dot does not break, so a line that wraps ends with the dot and the next one starts with the next part, never with a dot.
private const val GLUED_DOT = "\u00A0· "
