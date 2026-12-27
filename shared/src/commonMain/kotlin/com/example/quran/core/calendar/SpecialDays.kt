package com.example.quran.core.calendar

import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.language.words.CalendarDaysText
import com.example.quran.core.time.CalendarDay

/** Who observes a day, in the source's own words, where it names one. A day with no note is not marked. */
data class SpecialDay(private val nameWords: () -> String, val rule: Rule, private val noteWords: (() -> String)? = null) {
    val name: String get() = nameWords()
    val note: String? get() = noteWords?.invoke()

    /** When in the Hijri year the day falls: one day, one of several the sources give, a stretch, or the last Friday of a month. */
    sealed interface Rule {
        /** The Hijri month the day falls in (1 Muharram to 12 Dhul Hijjah). */
        val month: Int

        data class OnDay(override val month: Int, val day: Int) : Rule
        data class OneOf(override val month: Int, val days: List<Int>) : Rule
        data class Range(override val month: Int, val firstDay: Int, val lastDay: Int) : Rule
        data class LastFridayOf(override val month: Int) : Rule
    }

    /**
     * The Gregorian days of this special day in the Hijri [year]: one day for [Rule.OnDay] and [Rule.LastFridayOf], one for each date a source gives for [Rule.OneOf]
     * (the reader sees them all, because the sources do not agree), and each day of a [Rule.Range]. A date the month does not have in this count (a 30th of a 29 day month) is left out.
     */
    fun occurrences(year: Int, count: HijriCount, adjustmentDays: Int = 0): List<CalendarDay> {
        fun gregorian(month: Int, day: Int): CalendarDay? =
            if (day > HijriConverter.monthLength(year, month, count)) null else HijriConverter.toGregorian(HijriDate(year, month, day), count, adjustmentDays)
        return when (rule) {
            is Rule.OnDay -> listOfNotNull(gregorian(rule.month, rule.day))
            is Rule.OneOf -> rule.days.mapNotNull { gregorian(rule.month, it) }
            is Rule.Range -> (rule.firstDay..rule.lastDay).mapNotNull { gregorian(rule.month, it) }
            is Rule.LastFridayOf -> {
                val last = gregorian(rule.month, HijriConverter.monthLength(year, rule.month, count))
                    ?: error("The last day of month ${rule.month} of the Hijri year $year has no Gregorian day: the count has no such day")
                // Friday is 5 in CalendarDay.dayOfWeek, the Gregorian weekday of the day the reader sees.
                listOf(last.plusDays(-(last.dayOfWeek - FRIDAY).mod(7)))
            }
        }
    }

    companion object {
        private const val FRIDAY = 5
    }
}

/**
 * The days that matter, as Wikipedia's page on Islamic holidays gives them (read 2026-10-11, Project_Manag/Docs/Calendar/special_Days.md). The dates and the notes on who
 * observes a day are the source's words; nothing is added from memory. Which days the app shows by default is the owner's choice, so this is the whole list.
 */
object SpecialDays {
    private const val MUHARRAM = 1
    private const val SAFAR = 2
    private const val RABI_AL_AWWAL = 3
    private const val RAJAB = 7
    private const val SHABAN = 8
    private const val RAMADAN = 9
    private const val SHAWWAL = 10
    private const val DHUL_HIJJAH = 12

    private val entries: List<Pair<String, SpecialDay>> = listOf(
        "new_year" to SpecialDay({ CalendarDaysText.newYear }, SpecialDay.Rule.OnDay(MUHARRAM, 1)),
        "tasua" to SpecialDay({ CalendarDaysText.tasua }, SpecialDay.Rule.OnDay(MUHARRAM, 9), noteWords = { CalendarDaysText.shia }),
        "ashura" to SpecialDay({ CalendarDaysText.ashura }, SpecialDay.Rule.OnDay(MUHARRAM, 10)),
        "arbaeen" to SpecialDay({ CalendarDaysText.arbaeen }, SpecialDay.Rule.OneOf(SAFAR, listOf(20, 21)), noteWords = { CalendarDaysText.shia }),
        "eid_shuja" to SpecialDay({ CalendarDaysText.eidShuja }, SpecialDay.Rule.OnDay(RABI_AL_AWWAL, 9), noteWords = { CalendarDaysText.twelver }),
        "mawlid" to SpecialDay({ CalendarDaysText.mawlid }, SpecialDay.Rule.OnDay(RABI_AL_AWWAL, 12), noteWords = { CalendarDaysText.mawlidNote }),
        "raghaib" to SpecialDay({ CalendarDaysText.raghaib }, SpecialDay.Rule.OnDay(RAJAB, 2)),
        "miraj" to SpecialDay({ CalendarDaysText.miraj }, SpecialDay.Rule.OneOf(RAJAB, listOf(26, 27)), noteWords = { CalendarDaysText.disputed }),
        "baraat" to SpecialDay({ CalendarDaysText.baraat }, SpecialDay.Rule.OnDay(SHABAN, 15)),
        "ramadan" to SpecialDay({ CalendarDaysText.ramadanBegins }, SpecialDay.Rule.OnDay(RAMADAN, 1)),
        "qadr" to SpecialDay({ CalendarDaysText.qadr }, SpecialDay.Rule.OneOf(RAMADAN, listOf(21, 23, 25, 27, 29)), noteWords = { CalendarDaysText.qadrNote }),
        "last_friday" to SpecialDay({ CalendarDaysText.lastFriday }, SpecialDay.Rule.LastFridayOf(RAMADAN)),
        "fitr" to SpecialDay({ CalendarDaysText.fitr }, SpecialDay.Rule.OnDay(SHAWWAL, 1)),
        "arafah" to SpecialDay({ CalendarDaysText.arafah }, SpecialDay.Rule.OnDay(DHUL_HIJJAH, 9)),
        "adha" to SpecialDay({ CalendarDaysText.adha }, SpecialDay.Rule.OnDay(DHUL_HIJJAH, 10)),
        "hajj" to SpecialDay({ CalendarDaysText.hajj }, SpecialDay.Rule.Range(DHUL_HIJJAH, 8, 13)),
    )

    val all: List<SpecialDay> = entries.map { it.second }
    val byId: Map<String, SpecialDay> = entries.toMap().also {
        check(it.size == entries.size) { "A special-day identifier is listed twice" }
    }

    fun idOf(day: SpecialDay): String = entries.singleOrNull { it.second == day }?.first
        ?: error("The special day ${day.name} has no unique stable identifier in the catalogue")

}
