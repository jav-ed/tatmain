package com.example.quran.feature.calendar

import com.example.quran.core.calendar.hijriOf
import com.example.quran.core.model.Glance

/**
 * What the calendar says on its line of the main menu at the moment [nowUtcSeconds]: the Hijri month and year of today in the reader's way of counting and with the reader's
 * adjustment, and the day of the month as the figure. A day the count cannot answer has no figure and says so.
 */
fun calendarGlance(control: CalendarControl, nowUtcSeconds: Long): Glance {
    val hijri = control.settings.hijriOf(control.todayAt(nowUtcSeconds))?.date ?: return Glance(caption = "This way of counting has no date for today")
    return Glance(caption = "${hijri.monthName} ${hijri.year}", figure = hijri.day.toString())
}
