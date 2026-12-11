package com.example.quran.entries.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.calendar.dateLines
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.home.PrayerLineText
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.scene.skyNowOf
import com.example.quran.feature.prayer.PrayerControl

/** What the face of the home is made of at this moment: the sky, the lines of the day and the pill at the bottom. The home and the page of its starting picture show the same moment. */
internal class HomeMoment(val sky: SkyNow, val day: DateLines, val prayerLine: PrayerLineText)

/**
 * The moment of the home. The sky and the day are made again when the minute turns, not at every recomposition: the ink of the home is chosen from the sky, and that is work to do once for
 * each sky.
 */
@Composable
internal fun rememberHomeMoment(prayer: PrayerControl, calendar: CalendarControl): HomeMoment {
    val now by rememberNowSeconds(calendar.clock)
    val outlook = remember(prayer.settings, prayer.calendar, now) { prayerOutlook(prayer.settings, prayer.clock, now, prayer.calendar) }
    val sky = remember(outlook, now) { skyNowOf(outlook, MoonPhase.of(now)) }
    // The figure of the date that leads stands alone and large, the weekday and the other calendar's date quietly under it.
    val day = remember(calendar.settings, now) { calendar.settings.dateLines(calendar.todayAt(now), gregorianYear = false) }
    return HomeMoment(sky, day, prayerLineOf(outlook, use24Hours = prayer.settings.clock == ClockStyle.Hours24))
}
