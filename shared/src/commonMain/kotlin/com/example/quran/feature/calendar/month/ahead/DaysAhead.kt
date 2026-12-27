package com.example.quran.feature.calendar.month.ahead

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.SpecialDays
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.language.Words
import com.example.quran.core.language.words.CalendarDaysText
import com.example.quran.core.language.words.CalendarPageText
import com.example.quran.core.time.CalendarDay

/** A day the calendar counts to: its [name] as a reader says it, the next [date] of it and how many days are left (0 is today). */
data class DayAhead(val id: String, val name: String, val date: CalendarDay, val daysLeft: Int) {
    /** How much of the way from the last time to this one is behind the reader: 1 is the day itself. The year between two of them is taken as the longest Hijri year, a drawing needs no more. */
    val wayBehind: Float get() = 1 - daysLeft / LONGEST_YEAR

    private companion object {
        const val LONGEST_YEAR = 355f
    }
}

/**
 * The days the calendar counts to at its top: Ramadan and the two days of Eid (owner, 2026-12-24: how many days are left until Ramadan has to be there whenever the page opens). It looks
 * ahead from today and not along the calendar year, so there is always a next Ramadan, also after this year's is over. Every date follows the reader's count and adjustment.
 */
object DaysAhead {
    private const val RAMADAN = "ramadan"
    private const val FITR = "fitr"
    private const val RAMADAN_MONTH = 9
    private val NAMES get() = mapOf(RAMADAN to CalendarDaysText.ramadan, FITR to CalendarDaysText.fitr, "adha" to CalendarDaysText.adha)

    /** Nearest first. A day the count has no date for any more (the end of the Umm al-Qura table) is left out, and so are all of them where it has none for today. */
    fun from(today: CalendarDay, settings: CalendarSettings): List<DayAhead> {
        if (!HijriConverter.canAnswer(today, settings.count, settings.adjustmentDays)) return emptyList()
        val year = HijriConverter.toHijri(today, settings.count, settings.adjustmentDays).date.year
        val years = (year..year + 1).filter { it <= HijriConverter.lastYear(settings.count) }
        return NAMES.mapNotNull { (id, name) ->
            val day = SpecialDays.byId.getValue(id)
            val date = years.flatMap { day.occurrences(it, settings.count, settings.adjustmentDays) }.firstOrNull { it >= today } ?: return@mapNotNull null
            DayAhead(id, name, date, (date.epochDay - today.epochDay).toInt())
        }.sortedBy { it.daysLeft }
    }

    /** The day the page opens on: an Eid that is today, in Ramadan the Eid that ends it, and Ramadan at any other time. Null when the count has no such day left. */
    fun opening(days: List<DayAhead>, today: CalendarDay, settings: CalendarSettings): DayAhead? {
        if (days.isEmpty()) return null
        days.firstOrNull { it.daysLeft == 0 && it.id != RAMADAN }?.let { return it }
        val inRamadan = HijriConverter.toHijri(today, settings.count, settings.adjustmentDays).date.month == RAMADAN_MONTH
        val wanted = if (inRamadan) FITR else RAMADAN
        return days.firstOrNull { it.id == wanted } ?: days.first()
    }

    /** The words under the number of days left: "days until Ramadan". The day itself and the one before it are said in words and not as a number ([sentence]). */
    fun underNumber(day: DayAhead): String = CalendarPageText.daysUntil(day.name)

    /** Where the answer stands in [sentence], "46 days", "tomorrow", "today": from the number to the end, or the one word. */
    fun answer(day: DayAhead): IntRange {
        val words = sentence(day)
        val answer = when (day.daysLeft) {
            0 -> CalendarPageText.todayInSentence
            1 -> CalendarPageText.tomorrowInSentence
            else -> words.substring(words.indexOf(day.daysLeft.toString()))
        }
        val at = words.lastIndexOf(answer)
        check(at >= 0) { "The sentence of the days ahead does not hold its answer '$answer' in ${Words.language}: $words. Write both the same way in words/${Words.language.tag}/calendar/page.json." }
        return at until at + answer.length
    }

    /** "Ramadan inshallah in 46 days", "Eid al-Fitr inshallah tomorrow", "Ramadan begins today", "Eid al-Fitr is today". */
    fun sentence(day: DayAhead): String = when (day.daysLeft) {
        0 -> if (day.id == RAMADAN) CalendarPageText.beginsToday(day.name) else CalendarPageText.isToday(day.name)
        1 -> CalendarPageText.isTomorrow(day.name)
        else -> CalendarPageText.isIn(day.daysLeft, day.name)
    }
}
