package com.example.quran.core.prayer.schedule

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.calendar.count.HijriDay
import com.example.quran.core.calendar.HijriMonth
import com.example.quran.core.calendar.MonthGrid
import com.example.quran.core.calendar.hijriOf
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.times.PrayerTimesUnavailable
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.ZonedClock

/** One row of the month table: a day with its six times, or the reason it has none. The Hijri date is the reader's own count (null where that count cannot answer, the times do not depend on it). */
sealed interface MonthDay {
    val day: CalendarDay
    val hijri: HijriDay?

    /**
     * The six times of the day in the order of the clock. [limited] are the prayers the rule for far north places set, [parallel] is the latitude of the parallel that stands in
     * where the sun does not rise or set (the reader chose it), [ramadanIsha] says Isha is the Ramadan one of the Makkah method.
     */
    data class Times(
        override val day: CalendarDay,
        override val hijri: HijriDay?,
        val times: List<TimedPrayer>,
        val limited: List<Prayer>,
        val parallel: Double?,
        val ramadanIsha: Boolean,
    ) : MonthDay

    /** [sunDoesNotRiseOrSet] is true for a polar day or night, where the reader can choose to see the times of the 48th parallel. */
    data class NoTimes(override val day: CalendarDay, override val hijri: HijriDay?, val reason: String, val sunDoesNotRiseOrSet: Boolean) : MonthDay
}

/**
 * What the month page can be showing: it asks for what is missing, or it has every day of the month, or the reader's count has no such month. A month is one of the calendar that
 * leads ([Ready.lead]): the days of a Gregorian month (28 to 31) or of a Hijri month (29 or 30), whose [Ready.year] and [Ready.month] are those of that calendar.
 */
sealed interface MonthOutlook {
    data class NotSet(val needsPlace: Boolean, val needsMethod: Boolean) : MonthOutlook

    data class Ready(val place: PrayerPlace, val method: CalculationMethod, val lead: DateLead, val year: Int, val month: Int, val days: List<MonthDay>) : MonthOutlook

    /** The reader's count has no Hijri month for what the page was asked for: [reason] says where the count ends, and the page shows no month it cannot state. */
    data class OutsideCount(val reason: String) : MonthOutlook
}

// The six times of a day in the order of the clock; sunrise is a time, not a prayer.
private val TABLE_ORDER = listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

/**
 * The table of a Gregorian month (feature Z8): for every day of [month] of [year] the times at the reader's place with the reader's method, in the same way [prayerOutlook] works out
 * a single day (the same function, so the table and the page of today never disagree). A day the sun and the rules give no times for is a row with its reason, never a made up time. A
 * missing choice is [MonthOutlook.NotSet]: the page asks, it does not guess.
 */
fun prayerMonth(settings: PrayerSettings, clock: ZonedClock, year: Int, month: Int, calendar: CalendarSettings = CalendarSettings()): MonthOutlook {
    val days = (1..CalendarDay.daysInMonth(year, month)).map { CalendarDay(year, month, it) }
    return monthOf(settings, clock, DateLead.Gregorian, year, month, days) { calendar.hijriOf(it) }
}

/**
 * The same table for a Hijri month (29 or 30 days), the days being the Gregorian days the reader's count and adjustment give it. A month the count cannot state (Umm al-Qura outside its
 * table) is [MonthOutlook.OutsideCount] and not a table of guesses.
 */
fun prayerHijriMonth(settings: PrayerSettings, clock: ZonedClock, month: HijriMonth, calendar: CalendarSettings = CalendarSettings()): MonthOutlook {
    if (!MonthGrid.canShow(month, calendar.count)) return MonthOutlook.OutsideCount(outside(calendar.count, month.toString()))
    val cells = MonthGrid.of(month, calendar.count, calendar.adjustmentDays, calendar.weekStart).days
    cells.firstOrNull { !HijriConverter.canAnswer(it.gregorian, calendar.count, calendar.adjustmentDays) }?.let { return MonthOutlook.OutsideCount(outside(calendar.count, TimeText.dayText(it.gregorian))) }
    val hijriByDay = cells.associate { it.gregorian to HijriDay(it.hijri, it.confirmed) }
    return monthOf(settings, clock, DateLead.Hijri, month.year, month.month, cells.map { it.gregorian }) { hijriByDay.getValue(it) }
}

/** The month around [around] in the calendar the reader put first: a Hijri month where the Hijri date leads and the count can state it, a Gregorian month otherwise. */
fun prayerMonthAround(settings: PrayerSettings, clock: ZonedClock, around: CalendarDay, calendar: CalendarSettings): MonthOutlook {
    if (calendar.lead == DateLead.Gregorian) return prayerMonth(settings, clock, around.year, around.month, calendar)
    if (!HijriConverter.canAnswer(around, calendar.count, calendar.adjustmentDays)) return MonthOutlook.OutsideCount(outside(calendar.count, TimeText.dayText(around)))
    return prayerHijriMonth(settings, clock, MonthGrid.monthOf(around, calendar.count, calendar.adjustmentDays), calendar)
}

/**
 * The first day of the month before ([step] -1) or after (+1) the one [around] is in, in the calendar that leads, or null where the count has no such month (the arrow is then off:
 * the end of the Umm al-Qura table). A Gregorian month always has a neighbour.
 */
fun adjacentMonthStart(around: CalendarDay, calendar: CalendarSettings, step: Int): CalendarDay? {
    require(step == -1 || step == 1) { "A month moves one step either way, $step was asked for" }
    if (calendar.lead == DateLead.Gregorian) {
        val index = around.year * MONTHS_PER_YEAR + (around.month - 1) + step
        return CalendarDay(index.floorDiv(MONTHS_PER_YEAR), index.mod(MONTHS_PER_YEAR) + 1, 1)
    }
    val current = MonthGrid.monthOf(around, calendar.count, calendar.adjustmentDays)
    val target = if (step > 0) current.next() else current.previous()
    if (!MonthGrid.canShow(target, calendar.count)) return null
    return HijriConverter.toGregorian(HijriDate(target.year, target.month, 1), calendar.count, calendar.adjustmentDays)
}

private const val MONTHS_PER_YEAR = 12

private fun outside(count: HijriCount, what: String): String =
    "The ${count.displayName} count has dates for the Hijri years ${HijriConverter.firstYear(count)} to ${HijriConverter.lastYear(count)}, so $what is not in it."

private fun monthOf(settings: PrayerSettings, clock: ZonedClock, lead: DateLead, year: Int, month: Int, days: List<CalendarDay>, hijriOfDay: (CalendarDay) -> HijriDay?): MonthOutlook {
    val place = settings.place
    val method = settings.method
    if (place == null || method == null) return MonthOutlook.NotSet(needsPlace = place == null, needsMethod = method == null)

    val rows = days.map { day ->
        val hijri = hijriOfDay(day)
        try {
            val worked = timesOf(settings, method, place.coordinates, day)
            val times = TABLE_ORDER.map { prayer -> worked.times.timeForPrayer(prayer)!!.let { TimedPrayer(prayer, it, secondOfDayAt(clock, place.zoneId, it)) } }
            val limited = buildList {
                if (worked.times.fajrLimitedByRule) add(Prayer.FAJR)
                if (worked.times.ishaLimitedByRule) add(Prayer.ISHA)
            }
            MonthDay.Times(day, hijri, times, limited, worked.parallel, worked.ramadanIsha)
        } catch (stop: PrayerTimesUnavailable) {
            MonthDay.NoTimes(day, hijri, stop.reason, stop.sunDoesNotRiseOrSet)
        } catch (stop: UmmAlQuraOutOfRange) {
            MonthDay.NoTimes(day, hijri, stop.message, sunDoesNotRiseOrSet = false)
        }
    }
    return MonthOutlook.Ready(place, method, lead, year, month, rows)
}
