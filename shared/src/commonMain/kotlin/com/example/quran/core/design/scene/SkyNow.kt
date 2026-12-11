package com.example.quran.core.design.scene

import com.example.quran.core.calendar.MoonShape
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.design.scene.time.DayNow
import com.example.quran.core.design.scene.time.DayTimes
import com.example.quran.core.design.scene.time.SkyMoment

/**
 * The light and the moon of this moment, which the home draws and the pages of its settings show in the small pictures of the choices. [day] is the day of the place at this moment, with
 * which the settings try other hours of it; it is null where the prayer times cannot say (no place chosen, a day without times), and then the light is the calm one that is no hour.
 */
class SkyNow(val moment: SkyMoment, val moon: MoonShape, val day: DayNow?)

/**
 * The light for the moment the prayer times are made for: the six times of the day at the place give the sun on its path from sunrise to Maghrib, the moon on its path from Maghrib to
 * Fajr and the colors between ([SkyMoment.of]). Where the prayer times cannot say (no place chosen, a day without times) the sky is the calm one that is no hour: the picture never
 * pretends to know it.
 */
fun skyNowOf(outlook: PrayerOutlook, moon: MoonShape): SkyNow = when (outlook) {
    is PrayerOutlook.NotSet, is PrayerOutlook.Unavailable -> SkyNow(SkyMoment.Unset, moon, day = null)
    is PrayerOutlook.Ready -> {
        val day = DayNow(DayTimes.of(outlook), outlook.nowUtcSeconds)
        SkyNow(SkyMoment.of(day.times, day.nowUtcSeconds), moon, day)
    }
}
