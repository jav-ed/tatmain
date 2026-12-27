package com.example.quran.feature.prayer.month

import com.example.quran.core.calendar.DateLead
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.calendar.HijriMonth
import com.example.quran.core.language.words.PrayerMonthText
import com.example.quran.core.language.words.SharedTimeText
import com.example.quran.core.prayer.schedule.MonthDay
import com.example.quran.core.prayer.schedule.RAMADAN_ISHA_MINUTES
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.TimeText
import com.example.quran.feature.prayer.PrayerWords

/** Everything the month table says in words, in the natural voice: what the marks in the table mean, and where the Hijri months begin. Nothing here is Quran text. */
object PrayerMonthWords {
    /** "October 2026". */
    fun title(year: Int, month: Int): String = TimeText.monthOfYear(month, year)

    /** "Rabi' al-Thani to Jumada al-Ula 1448", the Hijri months the days of the table fall in, or null where the reader's count has no date for the first or the last day. */
    fun hijriSpan(days: List<MonthDay>): String? {
        val first = days.first().hijri?.date ?: return null
        val last = days.last().hijri?.date ?: return null
        if (first.year == last.year && first.month == last.month) return SharedTimeText.monthOfYear(first.monthName, first.year)
        if (first.year == last.year) return PrayerMonthText.spanInYear(first.monthName, last.monthName, first.year)
        return PrayerMonthText.span(first.monthName, first.year, last.monthName, last.year)
    }

    /** "Every day of Jumada al-Ula with its six times": what the row on the prayer page says about the month of today, the month of the calendar that leads. */
    fun rowLine(day: CalendarDay, hijri: HijriDate?, lead: DateLead): String {
        val month = if (lead == DateLead.Hijri && hijri != null) hijri.monthName else TimeText.monthName(day.month)
        return PrayerMonthText.everyDay(month)
    }

    /** "Jumada al-Ula 1448", the name of a Hijri month with its year. */
    fun hijriTitle(year: Int, month: Int): String = HijriMonth(year, month).toString()

    /** "October to November 2026", the Gregorian months the days of a Hijri month fall in. */
    fun gregorianSpan(days: List<MonthDay>): String = TimeText.monthSpan(days.first().day, days.last().day)

    /** The line before the first day of a Hijri month: "1 Jumada al-Ula 1448". */
    fun hijriMonthStart(date: HijriDate): String = date.toString()

    /** What the marks of this month mean, one sentence each, only for the marks that are in the table. */
    fun marks(days: List<MonthDay>, methodName: String, rule: HighLatitudeRule): List<String> {
        val worked = days.filterIsInstance<MonthDay.Times>()
        return buildList {
            if (worked.any { it.limited.isNotEmpty() }) {
                add(PrayerMonthText.asterisk(PrayerWords.rule(rule), methodName))
            }
            worked.firstOrNull { it.parallel != null }?.let {
                add(PrayerMonthText.dagger(it.parallel!!.toInt()))
            }
            if (worked.any { it.ramadanIsha }) add(PrayerMonthText.ramadanIsha(RAMADAN_ISHA_MINUTES))
        }
    }

    /** Why the days without times have none, said once for the days that share a reason and not in every row. The app shows no time it cannot work out. */
    fun withoutTimes(days: List<MonthDay>): List<String> = days.filterIsInstance<MonthDay.NoTimes>().groupBy { it.reason }.map { (reason, group) ->
        if (group.size == 1) PrayerMonthText.oneWithout(reason) else PrayerMonthText.manyWithout(group.size, reason)
    }
}
