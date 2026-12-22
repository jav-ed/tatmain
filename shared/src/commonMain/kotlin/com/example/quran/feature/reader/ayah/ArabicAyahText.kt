package com.example.quran.feature.reader.ayah

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.example.quran.core.audio.LitWord
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.StarBadge
import com.example.quran.core.design.typography.written

private const val MARKER_ID = "ayah-marker"
private const val SAVED_FILL_ALPHA = 0.30f

/**
 * One ayah in Arabic with its end marker (a star with the ayah number) right after the last word.
 *
 * The ayah text is appended to the string exactly as imported: nothing is added to it, not even a space.
 * The marker is an inline placeholder, drawn beside the text, and the gap in front of it is part of the
 * placeholder's width. That keeps the Quran text on screen identical to the imported text.
 *
 * The line breaker may put the marker alone on a new line when the last word fills the line. A star on its own
 * looks like a mistake and the Mushaf never does it, so when the layout reports it, the text is shown in two pieces
 * cut at its last space (see [splitBeforeLastWord]) and the last word moves down with its marker, as if the line
 * had broken one word earlier. The pieces together are the imported text. The orphan is seen once, in the layout
 * of the whole text, and that width is remembered: a different width (a turned phone) tries the whole text again.
 *
 * A text that closes the ayah with its own end sign ([endsAyah]) has no marker drawn beside it, so the number is never there twice; only a saved ayah has the gold star after the sign, without a
 * number. The sign is a character of the imported text like any other, and it is kept with the last word in the same way.
 *
 * [style] and [color] are the reader's own unless a view that shows the ayah in a lesser place says otherwise (the ayat around the one that plays in the player sheet are set smaller and
 * quieter); the marker follows the size of [style].
 */
@Composable
fun ArabicAyahText(
    text: String,
    number: Int,
    saved: Boolean,
    digits: NumberDigits,
    modifier: Modifier = Modifier,
    style: TextStyle = QuranTheme.typography.arabic,
    color: Color = QuranTheme.colors.text,
    endsAyah: Boolean = QuranTheme.typography.arabicEndsAyah,
    /** The word recited now, for the ayah that plays where the source times words; null everywhere else. */
    light: WordLight? = null,
    /** In the middle only where one ayah stands alone (the full view of the player). */
    align: TextAlign = TextAlign.Start,
) {
    val typography = QuranTheme.typography
    val ranges = remember(text, light?.skip) { light?.let { wordRanges(text, it.skip) } }
    // Read here, so that only this ayah is drawn again when the word moves on.
    val lit = light?.lit?.invoke()
    val litColor = QuranTheme.colors.accent
    // The light goes over from word to word in a short fade, so a fast recitation shimmers and does not flicker (design session, 2026-12-02).
    // [shown] is the word before and the word now; [fade] runs from the one to the other.
    var shown by remember { mutableStateOf<Pair<LitWord?, LitWord?>>(null to null) }
    val fade = remember { Animatable(1f) }
    val fadeSpec = motionSpec<Float>(Motion.QUICK_MILLIS)
    LaunchedEffect(lit) {
        if (lit == shown.second) return@LaunchedEffect
        shown = shown.second to lit
        fade.snapTo(0f)
        fade.animateTo(1f, fadeSpec)
    }
    val progress = fade.value
    val spans = listOfNotNull(
        shown.first?.let { it to lerp(litColor, color, progress) },
        shown.second?.let { it to lerp(color, litColor, progress) },
    )
    val fontSize = style.fontSize
    val marked = !endsAyah || saved
    val markerSize = fontSize * if (endsAyah) SAVED_ONLY_SCALE else MARKER_SCALE
    val gap = fontSize * MARKER_GAP_SCALE
    val numberSize = markerSize * if (number < THREE_DIGITS) NUMBER_SCALE else NUMBER_SCALE_THREE_DIGITS
    val density = LocalDensity.current

    val split = remember(text, endsAyah) { splitBeforeLastWord(text, endsAyah) }
    // The width, in pixels, at which the marker was seen alone. Null while the whole text is the thing to try.
    var orphanWidth by remember(text, number, fontSize) { mutableStateOf<Int?>(null) }
    val inline = mapOf(
        MARKER_ID to InlineTextContent(
            placeholder = Placeholder(width = (markerSize.value + gap.value).sp, height = markerSize, placeholderVerticalAlign = PlaceholderVerticalAlign.Center),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(with(density) { gap.toDp() }))
                StarBadge(
                    number = if (endsAyah) "" else number.written(digits),
                    size = with(density) { markerSize.toDp() },
                    // A saved ayah has a gold filled star, so it can be found again while scrolling.
                    fill = if (saved) QuranTheme.colors.ornament.copy(alpha = SAVED_FILL_ALPHA) else Color.Unspecified,
                    textStyle = typography.caption.copy(fontSize = numberSize, lineHeight = numberSize, fontWeight = FontWeight.Medium),
                )
            }
        },
    )
    if (split != null && orphanWidth != null) {
        Column(modifier.onSizeChanged { if (it.width != orphanWidth) orphanWidth = null }, horizontalAlignment = if (align == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start) {
            val headSpans = inPiece(split.head, ranges, spans)
            val tailSpans = inPiece(split.tail, ranges, spans, offset = split.head.length)
            QuranText(text = remember(split, headSpans) { coloured(split.head, headSpans) }, style = style, color = color, textAlign = align)
            val lastWord = remember(split, number, marked, tailSpans) {
                buildAnnotatedString {
                    append(coloured(split.tail, tailSpans))
                    if (marked) appendInlineContent(MARKER_ID, "($number)")
                }
            }
            QuranText(text = lastWord, style = style, color = color, textAlign = align, inlineContent = if (marked) inline else emptyMap())
        }
    } else {
        val litHere = inPiece(text, ranges, spans)
        val annotated = remember(text, number, marked, litHere) {
            buildAnnotatedString {
                append(coloured(text, litHere))
                if (marked) appendInlineContent(MARKER_ID, "($number)")
            }
        }
        QuranText(
            text = annotated,
            style = style,
            color = color,
            modifier = modifier,
            textAlign = align,
            inlineContent = if (marked) inline else emptyMap(),
            onTextLayout = { layout ->
                // The marker is the last character of the string, the text's own end sign the characters after its last space. If one begins the last line, it stands alone.
                val endOfWords = if (endsAyah) text.lastIndexOf(' ') + 1 else text.length
                val aloneOnLastLine = split != null && layout.lineCount > 1 && layout.getLineStart(layout.lineCount - 1) >= endOfWords
                if (aloneOnLastLine) orphanWidth = layout.layoutInput.constraints.maxWidth
            },
        )
    }
}

/** [text] as it is, with each range in its colour: a colour only, every character stays what was imported. */
private fun coloured(text: String, lit: List<Pair<IntRange, Color>>): AnnotatedString = buildAnnotatedString {
    append(text)
    lit.forEach { (range, color) -> addStyle(SpanStyle(color = color), range.first, range.last + 1) }
}

/** The words of [spans] that lie in [piece] (which begins at [offset] in the whole ayah), with their colours. */
private fun inPiece(piece: String, ranges: List<IntRange>?, spans: List<Pair<LitWord, Color>>, offset: Int = 0): List<Pair<IntRange, Color>> =
    if (ranges == null) emptyList() else spans.mapNotNull { (word, color) -> litRange(piece, ranges, word, offset)?.let { it to color } }

// The marker is a little smaller than the line, the number inside it smaller again, and the gap is a quarter line.
// The number is set in the interface font, not the Quran font: the Uthmanic Hafs font draws its own ring around digits.
// Three digits (ayah 100 and up) need a smaller number to stay inside the star.
private const val MARKER_SCALE = 1.0f

// The star of a saved ayah beside the text's own end sign has no number, so it is the smaller of the two.
private const val SAVED_ONLY_SCALE = 0.6f
private const val NUMBER_SCALE = 0.54f
private const val NUMBER_SCALE_THREE_DIGITS = 0.42f
private const val THREE_DIGITS = 100
private const val MARKER_GAP_SCALE = 0.3f
