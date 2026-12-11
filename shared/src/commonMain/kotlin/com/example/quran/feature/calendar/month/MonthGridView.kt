package com.example.quran.feature.calendar.month

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.calendar.DayCell
import com.example.quran.core.calendar.MonthGrid
import com.example.quran.core.calendar.SpecialDay
import com.example.quran.core.calendar.WeekStart
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.AtMostTextScale
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.TimeText
import com.example.quran.feature.calendar.CalendarWords

private val CELL_HEIGHT = 56.dp
private val CELL_SHAPE = RoundedCornerShape(12.dp)
private val SELECTED_RING = 1.5.dp
private const val FRIDAY = 5

// Seven columns of a phone are about 40 dp wide, so the numbers and the names of the grid grow at most this much with the system text (at twice the size "Mon" broke into "Mo" and "n"),
// and the cells grow with them so the two numbers of a day stay inside.
private const val GRID_MAX_TEXT_SCALE = 1.3f

/**
 * The month as a grid of weeks. Each day shows its Hijri number large and its Gregorian number small beside it in the same place, so the two calendars are read together. The
 * day it is today is filled with the accent, the day that is selected has a thin ring, and a day that matters carries a small dot in the ornament color. The head of the week
 * follows the reader's choice, and Friday's name is in the accent. A tap selects a day: the panel under the grid says what it is. The text of the grid grows at most [GRID_MAX_TEXT_SCALE] times.
 */
@Composable
fun MonthGridView(grid: MonthGrid, special: Map<CalendarDay, List<SpecialDay>>, today: CalendarDay, selected: CalendarDay, weekStart: WeekStart, onSelect: (CalendarDay) -> Unit) {
    AtMostTextScale(GRID_MAX_TEXT_SCALE) {
        val cellHeight = CELL_HEIGHT * LocalDensity.current.fontScale.coerceAtLeast(1f)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            WeekdayHeads(weekStart)
            grid.weeks.forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    week.forEach { cell ->
                        if (cell == null) {
                            Box(Modifier.weight(1f).height(cellHeight))
                        } else {
                            DayBox(cell, special[cell.gregorian].orEmpty(), cell.gregorian == today, cell.gregorian == selected, cellHeight, Modifier.weight(1f)) { onSelect(cell.gregorian) }
                        }
                    }
                }
            }
        }
    }
}

// The seven names at the head of the columns, from the day the week begins on. Friday is the day of the Jumu'ah prayer, so its name is in the accent.
@Composable
private fun WeekdayHeads(weekStart: WeekStart) {
    val colors = QuranTheme.colors
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        (0 until MonthGrid.DAYS_IN_WEEK).forEach { offset ->
            val isoDay = (weekStart.isoDay - 1 + offset) % MonthGrid.DAYS_IN_WEEK + 1
            QuranText(
                TimeText.weekdayShort(isoDay),
                QuranTheme.typography.caption.copy(fontWeight = if (isoDay == FRIDAY) FontWeight.SemiBold else FontWeight.Normal),
                color = if (isoDay == FRIDAY) colors.accent else colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).padding(vertical = Spacing.xs).semantics { contentDescription = TimeText.weekdayName(isoDay) },
            )
        }
    }
}

@Composable
private fun DayBox(cell: DayCell, special: List<SpecialDay>, isToday: Boolean, isSelected: Boolean, height: Dp, modifier: Modifier, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val ink = if (isToday) colors.onAccent else colors.text
    val quiet = if (isToday) colors.onAccent else colors.textSecondary
    // Today is the one filled cell. The selected day is a thin ring in the accent (in the gold on today's fill), the chosen state of the rest of the app, where it was a beige wash and a hard 2 dp outline.
    val fill = if (isToday) colors.accent else colors.background
    val outline = if (isToday) colors.ornament else colors.accent
    // The first day of a Gregorian month carries the name of the month, so a reader can see where the other calendar turns.
    val gregorian = if (cell.gregorian.day == 1) TimeText.shortDate(cell.gregorian) else cell.gregorian.day.toString()
    Box(
        modifier = modifier
            .height(height)
            .clip(CELL_SHAPE)
            .background(fill)
            .then(if (isSelected) Modifier.border(SELECTED_RING, outline, CELL_SHAPE) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = CalendarWords.cellSpoken(cell.gregorian, cell.hijri, isToday, special)
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            QuranText(cell.hijri.day.toString(), typography.body.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"), color = ink)
            QuranText(gregorian, typography.caption.copy(fontSize = 11.sp, lineHeight = 14.sp, fontFeatureSettings = "tnum"), color = quiet)
        }
        if (special.isNotEmpty()) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(6.dp).background(if (isToday) colors.onAccent else colors.ornament, CircleShape))
    }
}
