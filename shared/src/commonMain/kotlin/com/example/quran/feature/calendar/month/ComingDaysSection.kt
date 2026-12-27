package com.example.quran.feature.calendar.month

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.example.quran.core.calendar.SpecialDayInYear
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.CalendarPageText
import com.example.quran.core.time.CalendarDay
import com.example.quran.feature.calendar.ComingView
import com.example.quran.feature.calendar.days.SpecialDayRow
import com.example.quran.feature.calendar.days.rememberDayColumnWidth

/**
 * The next days that matter with the time left, nearest first. A row opens the calendar at the day (the first date still ahead of the days the sources give), so the reader sees it
 * in its month. The count of days is from today on the wall of the phone.
 */
@Composable
fun ComingDaysSection(view: ComingView, today: CalendarDay, onPick: (CalendarDay) -> Unit) {
    PageSection(CalendarPageText.coming) {
        when (view) {
            is ComingView.Unavailable -> QuranText(view.message, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            is ComingView.Shown -> if (view.days.isEmpty()) {
                QuranText(CalendarPageText.noneAfter, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
            } else Column {
                val columnWidth = rememberDayColumnWidth(months = true)
                view.days.forEachIndexed { index, entry ->
                    if (index > 0) HairlineDivider()
                    DayRow(entry, today, columnWidth, onPick)
                }
            }
        }
    }
}

@Composable
private fun DayRow(entry: SpecialDayInYear, today: CalendarDay, columnWidth: Dp, onPick: (CalendarDay) -> Unit) {
    val target = requireNotNull(entry.nextDate(today)) { "A day that is coming has a date that is not over: ${entry.day.name}" }
    SpecialDayRow(entry, today, columnWidth, Modifier.clickable(role = Role.Button) { onPick(target) })
}
