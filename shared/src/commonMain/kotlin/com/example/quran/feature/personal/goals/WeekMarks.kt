package com.example.quran.feature.personal.goals

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.WeekStart
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PersonalGoalText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.TimeText

/** How much of a day's portion the reader marked. */
internal enum class DayMark { Read, Part, Open }

/** One day of the week row: its ISO number (1 is Monday), what was marked and whether it is today. */
internal data class WeekDay(val isoDay: Int, val mark: DayMark, val isToday: Boolean, val isFuture: Boolean)

private const val DAYS_IN_WEEK = 7

/**
 * The seven days of the week that holds [today] (days since 1970), from the day the reader's weeks begin on. A day is Read when the ayat marked on it
 * reach the portion of the goal ([perDay]), Part when some were marked, and Open otherwise, the days to come among them.
 */
internal fun weekOf(today: Long, weekStart: WeekStart, perDay: Int, days: Map<Long, Int>): List<WeekDay> {
    val todayIso = CalendarDay.fromEpochDay(today).dayOfWeek
    val first = today - (todayIso - weekStart.isoDay + DAYS_IN_WEEK) % DAYS_IN_WEEK
    return (0 until DAYS_IN_WEEK).map { offset ->
        val day = first + offset
        val marked = days[day] ?: 0
        WeekDay(
            isoDay = (weekStart.isoDay - 1 + offset) % DAYS_IN_WEEK + 1,
            mark = when {
                marked >= perDay -> DayMark.Read
                marked > 0 -> DayMark.Part
                else -> DayMark.Open
            },
            isToday = day == today,
            isFuture = day > today,
        )
    }
}

/** The week as seven small marks under the progress: a gold disc for a day read, a ring for a day not read, and today's ring held in green. It is a look, not a count to keep up. */
@Composable
internal fun WeekMarks(week: List<WeekDay>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (day in week) DayMarkView(day)
    }
}

@Composable
private fun DayMarkView(day: WeekDay) {
    val colors = QuranTheme.colors
    val words = TimeText.weekdayName(day.isoDay)
    val marked = when (day.mark) {
        DayMark.Read -> PersonalGoalText.markRead
        DayMark.Part -> PersonalGoalText.markPart
        DayMark.Open -> if (day.isFuture) PersonalGoalText.markToCome else PersonalGoalText.markNothing
    }
    val spoken = listOfNotNull(words, PersonalGoalText.todaySpoken.takeIf { day.isToday }, marked).reduce(SharedStatesText::comma)
    Column(
        // A least height: the letter under the disc grows with the text size, and a fixed height cut its lower half at twice the size.
        Modifier.width(DAY_WIDTH).heightIn(min = DAY_HEIGHT).semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Box(Modifier.size(DISC_AREA), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(DISC_AREA)) {
                val center = Offset(size.width / 2, size.height / 2)
                val radius = DISC.toPx() / 2
                // Today holds a soft halo and a green ring, whatever was marked, so the eye finds the day first.
                if (day.isToday) drawCircle(colors.accent.copy(alpha = HALO_ALPHA), radius = radius + HALO.toPx(), center = center)
                when (day.mark) {
                    DayMark.Read -> drawCircle(colors.ornament, radius = radius, center = center)
                    DayMark.Part -> drawCircle(colors.ornament.copy(alpha = PART_ALPHA), radius = radius, center = center)
                    DayMark.Open -> Unit
                }
                if (day.mark != DayMark.Read) {
                    drawCircle(if (day.isToday) colors.accent else colors.ornament, radius = radius - RING.toPx() / 2, center = center, style = Stroke(RING.toPx()))
                }
            }
        }
        QuranText(
            TimeText.weekdayShort(day.isoDay).take(1),
            QuranTheme.typography.caption.copy(fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal),
            color = if (day.isToday) colors.text else colors.textSecondary,
        )
    }
}

private val DAY_WIDTH = 40.dp
private val DAY_HEIGHT = 64.dp
private val DISC_AREA = 40.dp
private val DISC = 24.dp
private val HALO = 5.dp
private val RING = 1.5.dp
private const val HALO_ALPHA = 0.12f
private const val PART_ALPHA = 0.35f
