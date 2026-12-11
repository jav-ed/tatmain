package com.example.quran.feature.calendar

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.dayAt

/**
 * What the calendar pages need from the app, in one object: the reader's choices as they are now, the way to change them (the app keeps and saves them) and the clock of the phone.
 * The pages never read the time from anywhere else, so a test or a tool can hand in a clock of its own. The day the calendar calls today is the day on the wall of the phone's own
 * time zone, not the day at the place of the prayer times.
 */
class CalendarControl(
    val settings: CalendarSettings,
    val change: ((CalendarSettings) -> CalendarSettings) -> Unit,
    val clock: ZonedClock,
    val notices: com.example.quran.feature.calendar.notices.CalendarNoticeControl? = null,
) {
    /** The wall date on the phone at the moment [nowUtcSeconds]. */
    fun todayAt(nowUtcSeconds: Long): CalendarDay = clock.dayAt(clock.deviceZoneId, nowUtcSeconds)
}
