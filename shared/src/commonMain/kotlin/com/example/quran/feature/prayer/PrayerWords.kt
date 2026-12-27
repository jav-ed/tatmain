package com.example.quran.feature.prayer

import com.example.quran.core.prayer.model.PrayerNames
import com.example.quran.core.calendar.CalendarNames
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.count.HijriDay
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.language.words.PrayerTimesText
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
    val CHOOSE_PLACE: String get() = PrayerTimesText.choosePlace

    /** "Umm al-Qura · 1 day later": the count is named under the date wherever a date is shown, with a word when the year is not confirmed. */
    fun hijriCount(hijri: HijriDay, calendar: CalendarSettings): String = CalendarNames.countLine(calendar).let { if (hijri.confirmed) it else PrayerTimesText.countNotConfirmed(it) }

    fun methodLine(placeName: String, methodName: String): String =
        PrayerTimesText.calculatedFor(placeName, methodName)

    fun rule(rule: HighLatitudeRule): String = when (rule) {
        HighLatitudeRule.TWILIGHT_ANGLE -> PrayerTimesText.ruleAngle
        HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> PrayerTimesText.ruleSeventh
        HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> PrayerTimesText.ruleMiddle
    }

    fun note(note: RuleNote, methodName: String): String = when (note) {
        is RuleNote.LimitedByRule -> {
            val which = note.prayers.map { PrayerNames.title(it) }.joinedWithAnd()
            PrayerTimesText.limitedByRule(which, rule(note.rule), methodName)
        }
        is RuleNote.ParallelUsed -> PrayerTimesText.parallelUsed(note.latitude.toInt())
        is RuleNote.RamadanIsha -> PrayerTimesText.ramadanIsha(note.minutes)
    }

    /** The title and the sentences of a day without times. */
    class NoTimes(val title: String, val body: String, val offersParallel: Boolean)

    fun noTimes(outlook: PrayerOutlook.Unavailable, methodName: String, parallelAlreadyChosen: Boolean): NoTimes = if (outlook.sunDoesNotRiseOrSet) {
        NoTimes(
            PrayerTimesText.noTimesToday(outlook.place.shownName),
            PrayerTimesText.noTimesTodayWhy(outlook.place.shownName, methodName) +
                if (parallelAlreadyChosen) " " + PrayerTimesText.parallelNotEither else " " + PrayerTimesText.parallelOffered,
            offersParallel = !parallelAlreadyChosen,
        )
    } else {
        NoTimes(PrayerTimesText.noTimesFor(TimeText.dayText(outlook.day)), PrayerTimesText.notAvailable(outlook.place.shownName, outlook.reason), offersParallel = false)
    }

    /** "Fajr ends at sunrise, 05:58": said while Fajr is the prayer that has begun. */
    fun fajrEnds(sunriseTime: String): String = PrayerTimesText.fajrEnds(sunriseTime)

    fun nightBasis(endsAtFajr: Boolean): String =
        if (endsAtFajr) PrayerTimesText.nightToFajr else PrayerTimesText.nightToSunrise

    fun nextHeading(prayer: Prayer, tomorrow: Boolean, friday: Boolean): String =
        PrayerNames.title(prayer, friday = friday && !tomorrow).let { if (tomorrow) PrayerTimesText.prayerTomorrow(it) else it }
}
