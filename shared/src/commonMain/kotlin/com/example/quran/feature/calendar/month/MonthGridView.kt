package com.example.quran.feature.calendar.month

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.DayCell
import com.example.quran.core.calendar.MonthGrid
import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.calendar.SpecialDay
import com.example.quran.core.calendar.WeekStart
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.components.text.FitText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.AtMostTextScale
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.TimeText
import com.example.quran.feature.calendar.CalendarWords
import com.example.quran.feature.calendar.month.sky.SmallMoon
import com.example.quran.feature.calendar.month.sky.nightOf
import com.example.quran.feature.calendar.month.sky.rememberSmallMoonFace

private val DAY_HEIGHT = 50.dp
private val DAY_CIRCLE = 46.dp
private val MOON_DAY_HEIGHT = 80.dp
private val MOON = 28.dp
private val MOON_RING = 36.dp
private val SELECTED_RING = 1.5.dp
private const val FRIDAY = 5

// Seven columns of a phone are about 44 dp wide, so the numbers and the names of the grid grow at most this much with the system text (at twice the size "Mon" broke into "Mo" and "n"),
// and the cells grow with them so the two numbers of a day stay inside.
private const val GRID_MAX_TEXT_SCALE = 1.3f

/** The height of one week, which [MonthPager] needs before a month is drawn: a week with moons is taller. */
@Composable
internal fun dayRowHeight(dayMoons: Boolean): Dp = (if (dayMoons) MOON_DAY_HEIGHT else DAY_HEIGHT) * LocalDensity.current.fontScale.coerceIn(1f, GRID_MAX_TEXT_SCALE)

/**
 * The days of a month in weeks. Each day shows its Hijri number large and its Gregorian number small under it, so the two calendars are read together. Today is the one filled day, the day that is
 * selected has a thin ring, and the number of a day that matters is gold. With [dayMoons] the moon of its night stands over every day. A tap selects a day: the sky over the grid says its
 * date and what is on it stands under the grid. The text grows at most [GRID_MAX_TEXT_SCALE] times.
 */
@Composable
internal fun MonthGridView(grid: MonthGrid, special: Map<CalendarDay, List<SpecialDay>>, today: CalendarDay, selected: CalendarDay, dayMoons: Boolean, onSelect: (CalendarDay) -> Unit) {
    val rowHeight = dayRowHeight(dayMoons)
    val face = if (dayMoons) rememberSmallMoonFace() else null
    AtMostTextScale(GRID_MAX_TEXT_SCALE) {
        Column(Modifier.fillMaxWidth()) {
            grid.weeks.forEach { week ->
                Row(Modifier.fillMaxWidth().height(rowHeight)) {
                    week.forEach { cell ->
                        if (cell == null) Box(Modifier.weight(1f))
                        else DayBox(cell, special[cell.gregorian].orEmpty(), cell.gregorian == today, cell.gregorian == selected, face, Modifier.weight(1f).height(rowHeight)) { onSelect(cell.gregorian) }
                    }
                }
            }
        }
    }
}

/** The seven names at the head of the columns, from the day the week begins on. They stay while the months pass under them. Friday is the day of the Jumu'ah prayer, so its name is in the accent. */
@Composable
internal fun WeekdayHeads(weekStart: WeekStart, modifier: Modifier = Modifier) = AtMostTextScale(GRID_MAX_TEXT_SCALE) {
    val colors = QuranTheme.colors
    Row(modifier.fillMaxWidth()) {
        (0 until MonthGrid.DAYS_IN_WEEK).forEach { offset ->
            val isoDay = (weekStart.isoDay - 1 + offset) % MonthGrid.DAYS_IN_WEEK + 1
            FitText(
                TimeText.weekdayShort(isoDay),
                QuranTheme.typography.caption.copy(fontWeight = if (isoDay == FRIDAY) FontWeight.SemiBold else FontWeight.Normal),
                color = if (isoDay == FRIDAY) colors.accent else colors.textSecondary,
                textAlign = TextAlign.Center,
                // An Urdu day has no short form, and "Thursday" is wider than its column on a phone of 360 dp.
                smallest = SMALLEST_WEEKDAY,
                modifier = Modifier.weight(1f).padding(vertical = Spacing.xs).semantics { contentDescription = TimeText.weekdayName(isoDay) },
            )
        }
    }
}

@Composable
private fun DayBox(cell: DayCell, special: List<SpecialDay>, isToday: Boolean, isSelected: Boolean, moonFace: ImageBitmap?, modifier: Modifier, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    Box(
        modifier
            .clip(ControlStyle.compact)
            // Without the flash of a press: the ring and the sky answer the tap at once.
            .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = CalendarWords.cellSpoken(cell.gregorian, cell.hijri, isToday, special)
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        // Today is filled and the selected day has the ring, with and without the moons. On today's own fill the ring is not needed: the filled day is the selected one unless another has a ring.
        val fill = if (isToday) colors.accent else Color.Transparent
        val ring = if (isSelected) Modifier.border(SELECTED_RING, colors.accent, CircleShape) else Modifier
        if (moonFace == null) Box(Modifier.size(DAY_CIRCLE * LocalDensity.current.fontScale.coerceAtLeast(1f)).background(fill, CircleShape).then(ring), contentAlignment = Alignment.Center) {
            Figures(cell, isToday, special.isNotEmpty())
        } else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Box(Modifier.size(MOON_RING).then(ring), contentAlignment = Alignment.Center) { SmallMoon(moonFace, remember(cell) { MoonPhase.atAge(nightOf(cell.gregorian)) }, Modifier.size(MOON)) }
            Box(Modifier.background(fill, ControlStyle.compact).padding(horizontal = Spacing.s)) { Figures(cell, isToday, special.isNotEmpty()) }
        }
    }
}

@Composable
private fun Figures(cell: DayCell, isToday: Boolean, matters: Boolean) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val ink = if (isToday) colors.onAccent else if (matters) colors.ornamentText else colors.text
    // The first day of a Gregorian month carries the name of the month, so a reader can see where the other calendar turns.
    val gregorian = if (cell.gregorian.day == 1) TimeText.shortDate(cell.gregorian) else cell.gregorian.day.toString()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        QuranText(cell.hijri.day.toString(), typography.barTitle.copy(fontFeatureSettings = "tnum", lineHeight = typography.body.fontSize * FIGURE_LINE), color = ink, maxLines = 1)
        QuranText(gregorian, typography.smallCaption.copy(fontFeatureSettings = "tnum", lineHeight = typography.smallCaption.fontSize * FIGURE_LINE), color = if (isToday) colors.onAccent else colors.textSecondary, maxLines = 1)
    }
}

// The two numbers of a day are one pair, closer than two lines of a text.
private const val FIGURE_LINE = 1.2f

private val SMALLEST_WEEKDAY = 10.dp
