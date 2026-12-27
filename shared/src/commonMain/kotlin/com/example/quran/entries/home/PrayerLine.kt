package com.example.quran.entries.home

import com.example.quran.core.language.words.HomeText
import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.time.TimeText
import com.example.quran.feature.home.PrayerLineText
import com.example.quran.feature.prayer.PrayerWords

/**
 * The pill at the bottom of the home, in its two tiers ([PrayerLineText]): the prayer that comes next with its time, and under it the time left; or in a few words why there is none. It is made
 * of the words of two features (the home and the prayer times), which do not know each other, so it lives in the layer that wires features together.
 */
fun prayerLineOf(outlook: PrayerOutlook, use24Hours: Boolean): PrayerLineText = when (outlook) {
    is PrayerOutlook.NotSet -> PrayerLineText(HomeText.placeNeeded)
    is PrayerOutlook.Unavailable -> PrayerLineText(PrayerTimesText.noTimesHome(outlook.place.shownName))
    is PrayerOutlook.Ready -> outlook.next?.let { next ->
        PrayerLineText(
            main = "${PrayerWords.nextHeading(next.prayer, next.tomorrow, outlook.friday)} ${TimeText.clockText(next.secondOfDay, use24Hours)}",
            rest = TimeText.timeLeftText(next.secondsLeft),
        )
    } ?: PrayerLineText(PrayerTimesText.nextNotKnown)
}
