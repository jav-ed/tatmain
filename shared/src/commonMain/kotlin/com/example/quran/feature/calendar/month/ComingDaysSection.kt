package com.example.quran.feature.calendar.month

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.calendar.DayTiming
import com.example.quran.core.calendar.SpecialDayInYear
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.time.CalendarDay
import com.example.quran.feature.calendar.CalendarWords
import com.example.quran.feature.calendar.ComingView

/**
 * The next days that matter with the time left, nearest first. A row opens the calendar at the day (the first date still ahead of the days the sources give), so the reader sees it
 * in its month. The count of days is from today on the wall of the phone.
 */
@Composable
fun ComingDaysSection(view: ComingView, today: CalendarDay, onPick: (CalendarDay) -> Unit) {
    PageSection("Coming days") {
        when (view) {
            is ComingView.Unavailable -> QuranText(view.message, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            is ComingView.Shown -> if (view.days.isEmpty()) {
                QuranText("There is no day that matters after today in the years this count covers.", QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            } else Column {
                view.days.forEachIndexed { index, entry ->
                    if (index > 0) HairlineDivider()
                    DayRow(entry, today, onPick)
                }
            }
        }
    }
}

/** One day that matters as a row of a list: its name, when it falls in both calendars, and the time left on the end side. Shared by the coming days and the days of a year. */
@Composable
fun SpecialDayRow(entry: SpecialDayInYear, today: CalendarDay, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val timing = entry.timing(today)
    val passed = timing == DayTiming.Passed
    val timingText = CalendarWords.timing(timing)
    val name = entry.day.name
    val dates = "${CalendarWords.hijriWhen(entry.day)} · ${CalendarWords.gregorianWhen(entry)}"
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = Spacing.s).semantics(mergeDescendants = true) { contentDescription = "$name, $dates, $timingText" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // The name of a day is a name, so it is in the serif of the app like the names of the main menu and the collections.
            QuranText(name, typography.entry.copy(fontSize = NAME_SIZE, lineHeight = NAME_LINE), color = if (passed) colors.textSecondary else colors.text)
            QuranText(dates, typography.caption, color = colors.textSecondary)
            entry.day.note?.let { QuranText(it, typography.caption, color = colors.textSecondary) }
        }
        QuranText(
            timingText,
            typography.caption.copy(fontWeight = if (timing == DayTiming.Today) FontWeight.SemiBold else FontWeight.Normal, fontFeatureSettings = "tnum"),
            color = if (timing == DayTiming.Today) colors.accent else colors.textSecondary,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun DayRow(entry: SpecialDayInYear, today: CalendarDay, onPick: (CalendarDay) -> Unit) {
    val target = requireNotNull(entry.nextDate(today)) { "A day that is coming has a date that is not over: ${entry.day.name}" }
    SpecialDayRow(entry, today, Modifier.clickable(role = Role.Button) { onPick(target) })
}

private val NAME_SIZE = 19.sp
private val NAME_LINE = 24.sp
