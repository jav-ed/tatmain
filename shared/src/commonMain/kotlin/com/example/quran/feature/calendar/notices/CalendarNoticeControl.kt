package com.example.quran.feature.calendar.notices

import com.example.quran.core.calendar.notices.CalendarNoticeScheduler
import com.example.quran.core.calendar.notices.CalendarNoticeSettings

/** Shared choices with the platform's notice access; absent on a platform that cannot schedule them. */
class CalendarNoticeControl(val settings: CalendarNoticeSettings, val change: ((CalendarNoticeSettings) -> CalendarNoticeSettings) -> Unit, val scheduler: CalendarNoticeScheduler)
