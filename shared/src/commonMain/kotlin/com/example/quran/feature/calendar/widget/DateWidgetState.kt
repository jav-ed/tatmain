package com.example.quran.feature.calendar.widget

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.calendar.dateLines
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.dayAt
import com.example.quran.core.time.midnightAfter
import com.example.quran.feature.calendar.CalendarView
import com.example.quran.feature.calendar.CalendarWords
import com.example.quran.feature.calendar.ComingView

/**
 * What the date widget says (Project_Manag/Docs/Widgets/date_Widget.md), for Android and later iOS: today in the calendar the reader put first, the other calendar beside it,
 * as the home shows the day, and on the larger faces the next day that matters, as the calendar page lists it. Today is the day on the wall of the phone's own zone, the
 * calendar's today. The widget is drawn again at the next midnight.
 */
class DateWidgetState(
    val date: DateLines,
    /** The nearest day that matters that is not over, or null where the reader's count has no Hijri date for today. */
    val coming: ComingDay?,
    val spoken: String,
    val redrawAtUtcSeconds: Long,
)

/** "Ramadan" with "in 52 days", "Tomorrow", a weekday within the week or "Today", in the calendar page's words. */
class ComingDay(val name: String, val timing: String)

fun dateWidgetState(settings: CalendarSettings, clock: ZonedClock, nowUtcSeconds: Long): DateWidgetState {
    val zone = clock.deviceZoneId
    val today = clock.dayAt(zone, nowUtcSeconds)
    val date = settings.dateLines(today)
    val coming = (CalendarView.comingFrom(today, settings) as? ComingView.Shown)?.days?.firstOrNull()
        ?.let { ComingDay(it.day.name, CalendarWords.timing(it.timing(today), today)) }
    // "10 Rajab 1448, Saturday, 19 December 2026": commas where the widget has a line or a dot, as the home's day says it.
    val spoken = listOfNotNull(date.lead, date.weekday, date.other, coming?.let { "${it.name}, ${it.timing}" }).joinToString(", ")
    return DateWidgetState(date, coming, spoken, clock.midnightAfter(today, zone, nowUtcSeconds))
}
