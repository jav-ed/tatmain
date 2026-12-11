package com.example.quran.entries.home.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.calendar.CalendarView
import com.example.quran.feature.calendar.MonthView
import com.example.quran.feature.calendar.month.ComingDaysSection
import com.example.quran.feature.calendar.month.MonthGridView
import com.example.quran.feature.home.HomeWords
import com.example.quran.core.design.components.overview.OverviewHeader

/**
 * The calendar over the home: the Hijri month of today as a grid with the Gregorian days beside the Hijri ones, today marked, and the days that matter that are coming. The pieces are
 * those of the calendar page, so the months and the way of counting are the reader's own. A tap on a day or on a coming day opens the calendar page. Where the reader's count has no
 * date for today it says so in the count's own words and offers the page.
 */
@Composable
fun CalendarOverview(control: CalendarControl, onOpenCalendar: () -> Unit) {
    val now by rememberNowSeconds(control.clock)
    val today = remember(control.settings, now) { control.todayAt(now) }
    val month = remember(control.settings, today) { CalendarView.monthOf(today, control.settings) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        when (month) {
            is MonthView.Unavailable -> {
                OverviewHeader(HomeWords.CALENDAR, null)
                QuranText(month.message, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
                TextButton("Open the calendar", onOpenCalendar, atStart = true)
            }
            is MonthView.Shown -> {
                OverviewHeader(month.grid.month.toString(), TimeText.monthSpan(month.grid.first, month.grid.last))
                MonthGridView(month.grid, month.special, today, selected = today, weekStart = control.settings.weekStart) { onOpenCalendar() }
                ComingDaysSection(CalendarView.comingFrom(today, control.settings), today) { onOpenCalendar() }
                HairlineDivider()
                MenuRow("The calendar", "The months, the days that matter, the converter", onOpenCalendar)
            }
        }
    }
}
