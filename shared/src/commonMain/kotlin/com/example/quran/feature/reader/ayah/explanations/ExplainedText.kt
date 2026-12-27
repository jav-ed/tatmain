package com.example.quran.feature.reader.ayah.explanations

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.core.model.translation.ExplainedLine

/**
 * A line of a translation with the small raised numbers of its explanations. The letters are the translation's own; only the numbers are ours to draw. They are written
 * into the text unseen, at their own size, so they have their room and never part from their word, and are drawn raised over it: a raised span would make its line taller than the others.
 * A tap on a number or close to it calls [onNumber] and stays away from the ayah under it, whose own tap opens its actions. [open] is the number whose explanation stands below, in the accent colour like its number there.
 * With [onNumber] null the numbers only point to the explanations, which then all stand below.
 */
@Composable
internal fun ExplainedText(line: ExplainedLine, open: Int?, style: TextStyle, color: Color, onNumber: ((Int) -> Unit)?, onLayout: (TextLayoutResult) -> Unit = {}, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val drawn = remember(line) { line.withRoomForNumbers() }
    val measurer = rememberTextMeasurer()
    val numberStyle = QuranTheme.typography.label.copy(fontSize = style.fontSize * NUMBER_SIZE, lineHeight = TextUnit.Unspecified, fontWeight = FontWeight.SemiBold, letterSpacing = 0.em)
    val places = remember(line) { line.numberPlaces() }
    var layout by remember(line) { mutableStateOf<TextLayoutResult?>(null) }
    val tapped by rememberUpdatedState(onNumber)
    val touch = if (onNumber == null) Modifier else Modifier
        .pointerInput(line) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val number = layout?.let { nearest(it, places, down.position, Spacing.touchTarget.toPx() / 2) } ?: return@awaitEachGesture
                down.consume()
                waitForUpOrCancellation()?.let { it.consume(); tapped?.invoke(number) }
            }
        }
        // A screen reader cannot aim at a number inside a text, so each one is an action of the line.
        .semantics {
            customActions = places.map { (number, _) ->
                CustomAccessibilityAction(if (number == open) ReaderPageText.closeExplanation(number) else ReaderPageText.readExplanation(number)) { tapped?.invoke(number); true }
            }
        }
    QuranText(
        drawn, style, modifier.then(touch).drawBehind {
            val result = layout ?: return@drawBehind
            for ((number, place) in places) {
                val written = measurer.measure(number.toString(), numberStyle)
                val box = result.boxOf(place)
                val baseline = result.multiParagraph.getLineBaseline(result.getLineForOffset(place.first))
                // The foot of the number stands where the middle of a small letter is.
                val foot = baseline - style.fontSize.toPx() * NUMBER_RAISE
                drawText(written, if (number == open) colors.accent else colors.ornamentText, Offset(box.center.x - written.size.width / 2f, foot - written.firstBaseline))
            }
        },
        color = color, onTextLayout = { layout = it; onLayout(it) },
    )
}

// The published letters, with each number written unseen at its place.
private fun ExplainedLine.withRoomForNumbers(): AnnotatedString = buildAnnotatedString {
    var from = 0
    for (mark in marks) {
        append(text.substring(from, mark.at))
        withStyle(SpanStyle(color = Color.Transparent, fontSize = NUMBER_SIZE.em, letterSpacing = NUMBER_AIR)) { append(mark.number.toString()) }
        from = mark.at
    }
    append(text.substring(from))
}

// Where each number stands in the drawn text, which is longer than the published one by the digits before it.
private fun ExplainedLine.numberPlaces(): List<Pair<Int, IntRange>> {
    var added = 0
    return marks.map { mark ->
        val digits = mark.number.toString().length
        val start = mark.at + added
        added += digits
        mark.number to (start until start + digits)
    }
}

private fun TextLayoutResult.boxOf(place: IntRange): Rect {
    val first = getBoundingBox(place.first)
    val last = getBoundingBox(place.last)
    return Rect(minOf(first.left, last.left), first.top, maxOf(first.right, last.right), first.bottom)
}

private fun nearest(layout: TextLayoutResult, places: List<Pair<Int, IntRange>>, at: Offset, reach: Float): Int? =
    places.map { (number, place) -> number to (layout.boxOf(place).center - at).getDistance() }.filter { it.second <= reach }.minByOrNull { it.second }?.first

// Shares of the size of the translation's letters.
private const val NUMBER_SIZE = 0.72f
private const val NUMBER_RAISE = 0.34f
private val NUMBER_AIR = 0.08.em
