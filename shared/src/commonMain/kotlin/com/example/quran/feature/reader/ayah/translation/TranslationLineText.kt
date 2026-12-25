package com.example.quran.feature.reader.ayah.translation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.text.Markup
import com.example.quran.core.model.text.MarkedText
import com.example.quran.core.model.text.TextMark
import com.example.quran.core.design.components.text.QuranText

/**
 * One line of a translation exactly as imported (feature S9). Where the file marks letters inside the line (the transliteration underlines and
 * bolds them) the marks are drawn and the tags are not printed, so the letters on screen are the file's letters and nothing else. A line
 * without markup is the plain text of before.
 */
@Composable
fun TranslationLineText(
    raw: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = QuranTheme.colors.text,
    textAlign: TextAlign = TextAlign.Unspecified,
) {
    if (!Markup.hasMarkup(raw)) {
        QuranText(raw, style, modifier, color, textAlign)
        return
    }
    val drawn = remember(raw) { Markup.parse(raw).drawn() }
    QuranText(drawn, style, modifier, color, textAlign)
}

private fun MarkedText.drawn(): AnnotatedString = buildAnnotatedString {
    append(plain)
    for (span in marks) {
        val style = when (span.mark) {
            TextMark.Underline -> SpanStyle(textDecoration = TextDecoration.Underline)
            TextMark.Bold -> SpanStyle(fontWeight = FontWeight.Bold)
            TextMark.Italic -> SpanStyle(fontStyle = FontStyle.Italic)
        }
        addStyle(style, span.start, span.end)
    }
}
