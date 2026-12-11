package com.example.quran.feature.calendar.days

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.calendar.DayTiming
import com.example.quran.core.calendar.SpecialDayInYear
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.forTextScale
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.time.CalendarDay
import com.example.quran.feature.calendar.CalendarWords

/**
 * The width of the figure column of a list of days: as wide as the widest figure, and as the widest month word where the month stands under the figure ([months]). It is
 * measured, so it grows with the reader's text size and never clips, and it is the same for every row, so the names start on one line.
 */
@Composable
fun rememberDayColumnWidth(months: Boolean): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val figure = figureStyle().forTextScale(density.fontScale)
    val month = QuranTheme.typography.caption
    return remember(measurer, density, figure, month, months) {
        val monthWidths = if (months) HijriDate.MONTH_NAMES.flatMap(::monthLines).map { measurer.measure(it, month).size.width } else emptyList()
        with(density) { (monthWidths + measurer.measure(WIDEST_FIGURE, figure).size.width).max().toDp() }
    }
}

/**
 * One day that matters as a row of a list, shared by the coming days and the days of a year. The Hijri day is the label that leads (the owner's rule), then the name, the
 * Gregorian dates with the time left, and what one figure cannot say. A list under month headings leaves the month out ([columnMonth] false). At large text the figure and
 * its month stand above the name, which keeps the whole width.
 */
@Composable
fun SpecialDayRow(entry: SpecialDayInYear, today: CalendarDay, columnWidth: Dp, modifier: Modifier = Modifier, columnMonth: Boolean = true) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val timing = entry.timing(today)
    val passed = timing == DayTiming.Passed
    val ink = if (passed) colors.textSecondary else colors.text
    val timingText = CalendarWords.timing(timing, today)
    val name = entry.day.name
    val month = HijriDate.MONTH_NAMES[entry.day.rule.month - 1]
    val dates = CalendarWords.gregorianWhen(entry)
    val note = CalendarWords.dayNote(entry.day)?.let(::keepChoiceTogether)
    val spoken = listOfNotNull(name, "${entry.firstHijriDay} $month", dates, timingText, note).joinToString(", ")
    // A date, a choice of two days and the time left never break inside themselves: the line breaks at the dot between them.
    val line = buildAnnotatedString {
        append(keepChoiceTogether(dates).replace(DAY_BEFORE_MONTH, "$1$NO_BREAK"))
        append("$NO_BREAK· ")
        if (timing == DayTiming.Today) withStyle(SpanStyle(color = colors.accent, fontWeight = FontWeight.SemiBold)) { append(timingText) }
        else append(timingText.replace(' ', NO_BREAK))
    }
    val figure = @Composable { figureModifier: Modifier -> QuranText("${entry.firstHijriDay}", figureStyle(), figureModifier, color = ink) }
    val words = @Composable { wordsModifier: Modifier ->
        Column(wordsModifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // The name of a day is a name, so it is in the serif of the app like the names of the main menu and the collections.
            QuranText(name, typography.entry.copy(fontSize = NAME_SIZE, lineHeight = NAME_LINE), color = ink)
            QuranText(line, typography.caption.copy(fontFeatureSettings = "tnum"), color = colors.textSecondary)
            note?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
        }
    }
    val row = modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = Spacing.m).semantics(mergeDescendants = true) { contentDescription = spoken }
    if (isLargeText()) {
        Column(row, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                figure(Modifier.alignByBaseline())
                if (columnMonth) QuranText(month, typography.caption, Modifier.alignByBaseline(), color = colors.textSecondary)
            }
            words(Modifier.fillMaxWidth())
        }
    } else {
        Row(row, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Column(Modifier.width(columnWidth)) {
                figure(Modifier)
                if (columnMonth) monthLines(month).forEach { QuranText(it, typography.caption, color = colors.textSecondary, maxLines = 1) }
            }
            words(Modifier.weight(1f))
        }
    }
}

@Composable
private fun figureStyle(): TextStyle = QuranTheme.typography.figure.copy(fontSize = FIGURE_SIZE, lineHeight = FIGURE_LINE)

// "Jumada al-Ula" is two lines under the figure, so one long month does not widen the column of every row.
private fun monthLines(month: String): List<String> = month.split(' ', limit = 2)

// "26 or 27" is one thing to read: a line never ends between the two days.
private fun keepChoiceTogether(words: String): String = words.replace(CHOICE_OF_TWO, "$1${NO_BREAK}or$NO_BREAK$2")

/** No Hijri month has a day of more digits, and the figures are all of one width. */
private const val WIDEST_FIGURE = "30"
private const val NO_BREAK = '\u00a0'
private val DAY_BEFORE_MONTH = Regex("(\\d) (?=\\p{Lu})")
private val CHOICE_OF_TWO = Regex("(\\d) or (\\d)")
private val FIGURE_SIZE = 32.sp
private val FIGURE_LINE = 34.sp
private val NAME_SIZE = 19.sp
private val NAME_LINE = 24.sp
