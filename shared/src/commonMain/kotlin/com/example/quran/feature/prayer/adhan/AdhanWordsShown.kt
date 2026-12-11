package com.example.quran.feature.prayer.adhan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

// The words in the middle of the adhan screen ([AdhanScreen]): the phrase being called with its neighbours, or the whole adhan as a quiet list.

// The phrase being called: the Arabic large, the transliteration under it in the serif's italic, the meaning small; the phrase before it above and the one after it below, a size smaller in the quiet
// ink, so the eye knows where the call stands. A screen reader is told each new phrase as it comes, and only that one. Where the room cannot hold the three (a phone on its side, the largest text, the
// card of the settings page over the screen), the phrase called stands alone: the neighbours are context, the phrase is the call.
@Composable
internal fun PhraseCalled(calling: AdhanShown.Calling, showMeaning: Boolean, scenery: AdhanScenery, modifier: Modifier) {
    val typography = QuranTheme.typography
    Layout(
        content = {
            calling.before?.let { Neighbour(it, scenery) } ?: Spacer(Modifier)
            Column(
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                QuranText(calling.line.arabic, typography.arabicTitle, color = scenery.ink, textAlign = TextAlign.Center)
                QuranText(calling.line.transliteration, typography.title.copy(fontStyle = FontStyle.Italic), color = scenery.ink, textAlign = TextAlign.Center)
                if (showMeaning) QuranText(calling.line.meaning, typography.caption, color = scenery.inkQuiet, textAlign = TextAlign.Center)
            }
            calling.after?.let { Neighbour(it, scenery) } ?: Spacer(Modifier)
        },
        modifier = modifier.softVeil(scenery.veil),
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0, maxHeight = Constraints.Infinity)
        val (before, called, after) = measurables.map { it.measure(loose) }
        val gap = Spacing.l.roundToPx()
        // The three in a column with a gap between each two that are there; an absent neighbour is an empty spacer and takes no gap.
        val column = listOf(before, called, after).filter { it.height > 0 }
        val whole = column.sumOf { it.height } + gap * (column.size - 1)
        val shown = if (whole <= constraints.maxHeight) column else listOf(called)
        val height = if (shown === column) whole else called.height
        layout(constraints.maxWidth, height) {
            var y = 0
            shown.forEach { line ->
                line.placeRelative((constraints.maxWidth - line.width) / 2, y)
                y += line.height + gap
            }
        }
    }
}

// A phrase around the one called: its Arabic and transliteration, smaller and in the quiet ink. It is context, so a screen reader skips it.
@Composable
private fun Neighbour(line: AdhanLine, scenery: AdhanScenery) {
    val typography = QuranTheme.typography
    val arabic = typography.arabicWords.let { it.copy(fontSize = it.fontSize * LIST_ARABIC, lineHeight = it.lineHeight * LIST_ARABIC) }
    Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally) {
        QuranText(line.arabic, arabic, color = scenery.inkQuiet, textAlign = TextAlign.Center)
        QuranText(line.transliteration, typography.caption.copy(fontStyle = FontStyle.Italic), color = scenery.inkQuiet, textAlign = TextAlign.Center)
    }
}

// Every phrase once, as a calm list, while the voice has no checked phrase times: nothing is lit, because nothing knows which one is called. It scrolls where large text needs more room.
@Composable
internal fun WholeAdhan(lines: List<AdhanLine>, showMeaning: Boolean, scenery: AdhanScenery, modifier: Modifier) {
    val typography = QuranTheme.typography
    Column(
        modifier.softVeil(scenery.veil).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        // A size smaller than the Arabic of the reader, so the whole adhan fits on a phone at the normal text size and reads as a list, not as the phrase called.
        val arabic = typography.arabicWords.let { it.copy(fontSize = it.fontSize * LIST_ARABIC, lineHeight = it.lineHeight * LIST_ARABIC) }
        for (line in lines) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                QuranText(line.arabic, arabic, color = scenery.ink, textAlign = TextAlign.Center)
                QuranText(line.transliteration, typography.caption.copy(fontStyle = FontStyle.Italic), color = scenery.inkQuiet, textAlign = TextAlign.Center)
                if (showMeaning) QuranText(line.meaning, typography.caption, color = scenery.inkQuiet, textAlign = TextAlign.Center)
            }
        }
    }
}

// A soft round veil behind the words in the middle, strongest at their center and gone before the edges, so the phrase reads on any sky without a box around it.
private fun Modifier.softVeil(veil: Color?): Modifier = if (veil == null) this else drawBehind {
    val radius = maxOf(size.width, size.height) * VEIL_SPREAD
    drawCircle(Brush.radialGradient(0f to veil.copy(alpha = VEIL_ALPHA), 1f to veil.copy(alpha = 0f), center = center, radius = radius), radius, center)
}

private const val VEIL_ALPHA = 0.45f
private const val LIST_ARABIC = 0.6f
private const val VEIL_SPREAD = 0.75f
