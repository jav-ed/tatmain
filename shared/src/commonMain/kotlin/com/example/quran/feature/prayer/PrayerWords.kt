package com.example.quran.feature.prayer

import com.example.quran.core.calendar.CalendarNames
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.count.HijriDay
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.RuleNote
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.time.TimeText

/**
 * Our own words on the prayer times page, in one place, in the natural voice (Project_Manag/Docs/Brand/natural_Voice.md): what is true now is said in the present, a future
 * carries inshallah inside the sentence. They say what the page knows and what it does not: the times are calculated from the sun, they are not an official timetable.
 */
object PrayerWords {
    const val CHOOSE_PLACE = "Choose your place"

    /** "Umm al-Qura · 1 day later": the count is named under the date wherever a date is shown, with a word when the year is not confirmed. */
    fun hijriCount(hijri: HijriDay, calendar: CalendarSettings): String = CalendarNames.countLine(calendar) + if (hijri.confirmed) "" else " (not confirmed for this year)"

    fun methodLine(placeName: String, methodName: String): String =
        "Calculated for $placeName by $methodName, from the position of the sun. It is not an official timetable, and an authority's own table can differ by a minute or more."

    fun rule(rule: HighLatitudeRule): String = when (rule) {
        HighLatitudeRule.TWILIGHT_ANGLE -> "by the angle"
        HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> "one seventh of the night"
        HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> "the middle of the night"
    }

    fun note(note: RuleNote, methodName: String): String = when (note) {
        is RuleNote.LimitedByRule -> {
            val which = note.prayers.joinToString(" and ") { PrayerNames.title(it) }
            "The twilight is long compared with the night at your place today, so $which follow the rule for far north places (${rule(note.rule)}) and not the angle of $methodName alone."
        }
        is RuleNote.ParallelUsed -> "The sun does not rise or set at your place today. These are the times of the ${note.latitude.toInt()}th parallel at your longitude, as you chose."
        is RuleNote.RamadanIsha -> "It is Ramadan: with this method Isha is ${note.minutes} minutes after Maghrib, and 90 on the other days."
    }

    fun qibla(degrees: Double): String = "Qibla is ${degrees.toInt()}° from true north, clockwise."

    /** The title and the sentences of a day without times. */
    class NoTimes(val title: String, val body: String, val offersParallel: Boolean)

    fun noTimes(outlook: PrayerOutlook.Unavailable, methodName: String, parallelAlreadyChosen: Boolean): NoTimes = if (outlook.sunDoesNotRiseOrSet) {
        NoTimes(
            "No times today at ${outlook.place.name}",
            "Around this day the sun does not rise or set at ${outlook.place.name}, so Fajr and Isha cannot be found from the angles of $methodName. The app shows no time it cannot work out." +
                if (parallelAlreadyChosen) " The times of the 48th parallel are not available either." else " You can ask for the times of the 48th parallel at your longitude instead. They are named as that wherever they show.",
            offersParallel = !parallelAlreadyChosen,
        )
    } else {
        NoTimes("No times for ${TimeText.dayText(outlook.day)}", "At ${outlook.place.name} the times are not available: ${outlook.reason}.", offersParallel = false)
    }

    /** "Fajr ends at sunrise, 05:58": said while Fajr is the prayer that has begun. */
    fun fajrEnds(sunriseTime: String): String = "Fajr time ends at sunrise, $sunriseTime."

    fun nightBasis(endsAtFajr: Boolean): String =
        if (endsAtFajr) "The night is counted from Maghrib to Fajr, the way of this method." else "The night is counted from Maghrib to sunrise."

    fun nextHeading(prayer: Prayer, tomorrow: Boolean, friday: Boolean): String =
        PrayerNames.title(prayer, friday = friday && !tomorrow) + if (tomorrow) " tomorrow" else ""
}
