package com.example.quran.feature.calendar

import com.example.quran.core.calendar.dateLines
import com.example.quran.core.model.words.Glance

/** Keep each day beside its month and honor the reader’s calendar order and adjustment. */
fun calendarGlance(control: CalendarControl, nowUtcSeconds: Long): Glance {
    val dates = control.settings.dateLines(control.todayAt(nowUtcSeconds), gregorianYear = false, hijriYear = false)
    return Glance(figure = dates.lead, caption = dates.other)
}
