package com.example.quran.feature.calendar

import com.example.quran.core.calendar.dateLines
import com.example.quran.core.model.Glance

/** Keep each day beside its month and honor the reader’s calendar order and adjustment. */
fun calendarGlance(control: CalendarControl, nowUtcSeconds: Long): Glance {
    val dates = control.settings.dateLines(control.todayAt(nowUtcSeconds), gregorianYear = false)
    return Glance(caption = listOfNotNull(dates.lead, dates.other).joinToString(" · "))
}
