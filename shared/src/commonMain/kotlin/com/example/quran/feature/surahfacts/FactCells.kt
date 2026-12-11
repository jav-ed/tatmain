package com.example.quran.feature.surahfacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme

private val COUNT_SIZE = 32.sp
private val COUNT_LINE = 38.sp

/** A fact with its name over it in the gold of the section labels and what is known under it in the voice face of the figures. A screen reader hears the two as one thing, "Ayat, 78". */
@Composable
internal fun FactCell(fact: Fact, modifier: Modifier = Modifier, figure: TextStyle = QuranTheme.typography.figure) {
    Column(modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        QuranText(fact.label, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
        QuranText(fact.value, figure)
    }
}

/** The counts of the surah across the page, as large as the page gets. At a large text size they wrap onto a second line, where three columns would break the figures in the middle of a number. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CountsRow(counts: List<Fact>) {
    val figure = QuranTheme.typography.figure.copy(fontSize = COUNT_SIZE, lineHeight = COUNT_LINE)
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = Spacing.l),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
        maxItemsInEachRow = counts.size,
    ) {
        counts.forEach { FactCell(it, figure = figure) }
    }
}

/** Two facts side by side in two columns of one width. A value of words wraps inside its column. At the larger text sizes they stand one under the other, where two columns broke "Medinan" and "revelation" in the middle of the word. */
@Composable
internal fun PairRow(pair: List<Fact>) {
    require(pair.size == 2) { "A pair of facts has two facts, this one has ${pair.size}: ${pair.map { it.label }}" }
    if (isLargeText()) {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            pair.forEach { FactCell(it, Modifier.fillMaxWidth()) }
        }
        return
    }
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
        pair.forEach { FactCell(it, Modifier.weight(1f)) }
    }
}
