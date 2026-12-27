package com.example.quran.feature.prayer.times

import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.prayer.schedule.FastPhase
import com.example.quran.core.prayer.schedule.RamadanDay
import com.example.quran.core.time.TimeText

/** What the Ramadan card says, in the natural voice. The times are the times of the page; nothing here is Quran text and nothing is a ruling: Imsak is the reader's own choice. */
object RamadanWords {
    /** "Ramadan 1448 · day 12", the small gold line on top of the card. */
    fun label(day: RamadanDay): String = PrayerTimesText.ramadanDay(day.hijriYear, day.dayNumber)

    /** The line the card is about: the time to the next change of the fast, or that the fast of today is over. */
    fun headline(day: RamadanDay): String = when (day.phase) {
        FastPhase.BeforeFast -> PrayerTimesText.fastBegins(TimeText.timeLeftText(day.secondsLeft!!))
        FastPhase.Fasting -> PrayerTimesText.iftarIn(TimeText.timeLeftText(day.secondsLeft!!))
        FastPhase.Broken -> PrayerTimesText.fastOver
    }

    /** For a screen reader: the day of the month, the headline and the time it is about. */
    fun spoken(day: RamadanDay, iftarTime: String, beginsTime: String): String {
        val place = PrayerTimesText.ramadanDayOf(day.hijriYear, day.dayNumber, day.daysInMonth)
        return when (day.phase) {
            FastPhase.BeforeFast -> PrayerTimesText.spokenBefore(place, TimeText.timeLeftSpoken(day.secondsLeft!!), beginsTime, iftarTime)
            FastPhase.Fasting -> PrayerTimesText.spokenFasting(place, TimeText.timeLeftSpoken(day.secondsLeft!!), iftarTime)
            FastPhase.Broken -> PrayerTimesText.spokenBroken(place, iftarTime)
        }
    }

    /** The caption under the headline: where the day is in the fast. */
    fun caption(day: RamadanDay, iftarTime: String, beginsTime: String): String = when (day.phase) {
        FastPhase.BeforeFast -> PrayerTimesText.captionBefore(beginsTime, iftarTime)
        FastPhase.Fasting -> PrayerTimesText.captionFasting(iftarTime)
        FastPhase.Broken -> PrayerTimesText.captionBroken(iftarTime)
    }
}
