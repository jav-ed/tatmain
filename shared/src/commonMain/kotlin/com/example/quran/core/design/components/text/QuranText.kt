package com.example.quran.core.design.components.text

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.layout.forTextScale
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.Words

/**
 * Text in a theme style and color. The app builds on `foundation`, so there is no ready-made Text with a
 * content color: this is the one place that joins a style from QuranTypography with a color from QuranColors. A big size (a title, a figure, a name) grows at
 * most 1.3 times however large the system text is set, see [forTextScale]; the text a reader reads grows in full.
 */
@Composable
fun QuranText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = QuranTheme.colors.text,
    textAlign: TextAlign = TextAlign.Unspecified,
    /** More lines than this are cut off, with an ellipsis when [overflow] says so. */
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    // Mirroring moves a label to the opposite edge without reversing the punctuation inside its words.
    val alignment = if (textAlign == TextAlign.Unspecified && style.textDirection == TextDirection.ContentOrLtr &&
        LocalLayoutDirection.current == LayoutDirection.Rtl
    ) TextAlign.Right else textAlign
    BasicText(
        text = (if (style.textDirection == TextDirection.ContentOrLtr) Words.partsFromTheRight(text) else null) ?: text, modifier = modifier,
        style = style.forTextScale(LocalDensity.current.fontScale).copy(color = color, textAlign = alignment),
        maxLines = maxLines, overflow = overflow,
    )
}

/** The same for text that is already an AnnotatedString (for example the Arabic text with its inline markers). */
@Composable
fun QuranText(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = QuranTheme.colors.text,
    textAlign: TextAlign = TextAlign.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    inlineContent: Map<String, androidx.compose.foundation.text.InlineTextContent> = emptyMap(),
    onTextLayout: (TextLayoutResult) -> Unit = {},
) {
    BasicText(text = text, modifier = modifier, style = style.copy(color = color, textAlign = textAlign), maxLines = maxLines, inlineContent = inlineContent, onTextLayout = onTextLayout)
}
