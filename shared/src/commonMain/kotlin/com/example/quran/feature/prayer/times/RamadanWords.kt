package com.example.quran.feature.prayer.times

import com.example.quran.core.prayer.schedule.FastPhase
import com.example.quran.core.prayer.schedule.RamadanDay
import com.example.quran.core.time.TimeText

/** What the Ramadan card says, in the natural voice. The times are the times of the page; nothing here is Quran text and nothing is a ruling: Imsak is the reader's own choice. */
object RamadanWords {
    /** "Ramadan 1448 · day 12", the small gold line on top of the card. */
    fun label(day: RamadanDay): String = "Ramadan ${day.hijriYear} · day ${day.dayNumber}"

    /** The line the card is about: the time to the next change of the fast, or that the fast of today is over. */
    fun headline(day: RamadanDay): String = when (day.phase) {
        FastPhase.BeforeFast -> "The fast begins ${TimeText.timeLeftText(day.secondsLeft!!)}"
        FastPhase.Fasting -> "Iftar ${TimeText.timeLeftText(day.secondsLeft!!)}"
        FastPhase.Broken -> "The fast of today is over"
    }

    /** For a screen reader: the day of the month, the headline and the time it is about. */
    fun spoken(day: RamadanDay, iftarTime: String, beginsTime: String): String {
        val place = "Ramadan ${day.hijriYear}, day ${day.dayNumber} of ${day.daysInMonth}"
        return when (day.phase) {
            FastPhase.BeforeFast -> "$place. The fast begins ${TimeText.timeLeftSpoken(day.secondsLeft!!)}, at $beginsTime. Iftar is at $iftarTime."
            FastPhase.Fasting -> "$place. Iftar ${TimeText.timeLeftSpoken(day.secondsLeft!!)}, at $iftarTime."
            FastPhase.Broken -> "$place. The fast of today is over. Iftar was at $iftarTime. May Allah accept your fast."
        }
    }

    /** The caption under the headline: where the day is in the fast. */
    fun caption(day: RamadanDay, iftarTime: String, beginsTime: String): String = when (day.phase) {
        FastPhase.BeforeFast -> "The fast begins at $beginsTime, and iftar is at $iftarTime."
        FastPhase.Fasting -> "At $iftarTime, with Maghrib."
        FastPhase.Broken -> "Iftar was at $iftarTime. May Allah accept your fast."
    }
}
