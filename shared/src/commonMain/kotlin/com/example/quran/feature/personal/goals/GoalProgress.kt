package com.example.quran.feature.personal.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PersonalGoalText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.model.AyahNumbering
import com.example.quran.core.model.QuranMetadata

/**
 * How far the reader is, in the thirty juz: a segment for each, the ones read filled, the one being read in part and the rest only a hairline. Under it the juz being read in words, and
 * the whole count of ayat as the quiet second fact. There is no streak and no red: an unfilled segment is only a juz not yet read. The segments are measured in dp and not in text, so at
 * large text they stay on one line, and the words under them take the lines they need.
 */
@Composable
internal fun GoalProgress(plan: ReadingPlan, numbering: AyahNumbering, metadata: QuranMetadata) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val progress = remember(plan.goal, plan.doneAyahs, numbering, metadata) { juzProgressOf(plan, numbering, metadata) }
    val current = progress.current
    val inAll = PersonalGoalText.inAll(withThousands(plan.doneAyahs), withThousands(plan.total))
    val percent = PersonalGoalText.percent(plan.percent)
    // From large text the words after the juz do not fit its line: they take a line of their own in the normal line height, as the figure of the goal did before.
    val large = isLargeText()
    Column(Modifier.padding(top = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        JuzSegments(progress.fills, Modifier.padding(vertical = Spacing.xs))
        if (current == null) {
            QuranText(PersonalGoalText.allJuz, typography.entry, color = colors.accent)
        } else {
            val detail = PersonalGoalText.ofAyat(current.read, current.size)
            QuranText(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.accent)) { append(SharedPlacesText.juzNumber(current.juz)) }
                    if (!large) withStyle(typography.body.toSpanStyle().copy(color = colors.textSecondary)) { append(SharedStatesText.comma("", detail)) }
                },
                style = typography.entry,
            )
            if (large) QuranText(detail, typography.body, color = colors.textSecondary)
        }
        // The whole count is two facts: from large text the percent takes a line of its own, so a lone "percent" is never left on the second line.
        if (large) {
            QuranText(inAll, typography.caption, color = colors.textSecondary)
            QuranText(percent, typography.caption, color = colors.textSecondary)
        } else {
            QuranText("$inAll · $percent", typography.caption, color = colors.textSecondary)
        }
    }
}

/** Thirty segments in a row, each a hairline with its read part drawn over it in the gold, so a juz not yet read is still there. */
@Composable
private fun JuzSegments(fills: List<Float>, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    // A screen reader hears the words under the segments, not thirty empty pieces.
    Row(modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(GAP)) {
        fills.forEach { fill ->
            Box(Modifier.weight(1f).height(SEGMENT_HEIGHT), contentAlignment = Alignment.CenterStart) {
                Box(Modifier.fillMaxWidth().height(HAIRLINE).background(colors.divider))
                if (fill > 0f) Box(Modifier.fillMaxWidth(fill).fillMaxHeight().clip(RoundedCornerShape(SEGMENT_CORNER)).background(colors.ornament))
            }
        }
    }
}

// Short dashes, not dots: at nine dp wide a full segment of ten dp tall would be a circle, and thirty circles read as a rating and not as thirty parts of one road.
private val SEGMENT_HEIGHT = 6.dp
private val SEGMENT_CORNER = 2.dp
private val HAIRLINE = 1.5.dp
private val GAP = 3.dp
