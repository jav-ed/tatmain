package com.example.quran.core.calendar.notices

import com.example.quran.core.calendar.CalendarNames
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.SpecialDay
import com.example.quran.core.calendar.SpecialDays
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.calendar.count.HijriDate
import com.example.quran.core.language.words.CalendarNoticesText
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.dayAt
import com.example.quran.core.time.secondOfDayAt
import kotlinx.serialization.Serializable

/** Rendered metadata only: no Quran text, location or personal note enters a scheduled notice. */
@Serializable
data class CalendarNotice(val id: String, val utcSeconds: Long, val expiresUtcSeconds: Long, val day: Long, val zoneId: String, val title: String, val text: String) {
    init {
        require(id.isNotBlank() && title.isNotBlank() && text.isNotBlank() && zoneId.isNotBlank()) { "A calendar notice needs its id, title, text and time zone" }
        require(expiresUtcSeconds > utcSeconds) { "Calendar notice $id expires before its scheduled time" }
    }

    /** A delayed reminder cannot claim 'tomorrow' after its own day, time window or device zone has changed. */
    fun mayDeliver(clock: ZonedClock, now: Long): Boolean = now >= utcSeconds && now < expiresUtcSeconds &&
        clock.deviceZoneId == zoneId && clock.dayAt(zoneId, now).epochDay == day
}

sealed interface CalendarNoticeOutlook {
    data object Off : CalendarNoticeOutlook
    data object OutsideCount : CalendarNoticeOutlook
    data class Planned(val notices: List<CalendarNotice>, val through: CalendarDay) : CalendarNoticeOutlook
}

/** One quiet reminder per civil day, at local noon the day before every selected source date. */
fun calendarNoticePlan(calendar: CalendarSettings, choices: CalendarNoticeSettings, clock: ZonedClock, now: Long = clock.nowUtcSeconds(), includeDue: Boolean = false): CalendarNoticeOutlook {
    if (choices.enabledIds.isEmpty()) return CalendarNoticeOutlook.Off
    val zone = clock.deviceZoneId
    val today = clock.dayAt(zone, now)
    if (!HijriConverter.canAnswer(today, calendar.count, calendar.adjustmentDays)) return CalendarNoticeOutlook.OutsideCount
    val year = HijriConverter.toHijri(today, calendar.count, calendar.adjustmentDays).date.year
    val lastYear = HijriConverter.lastYear(calendar.count)
    val lastDate = HijriConverter.toGregorian(HijriDate(lastYear, 12, HijriConverter.monthLength(lastYear, 12, calendar.count)), calendar.count, calendar.adjustmentDays)
    val through = minOf(today.plusDays(365), lastDate.plusDays(-1))
    if (through < today) return CalendarNoticeOutlook.OutsideCount
    val occurrences = (year..minOf(year + 2, lastYear)).flatMap { y ->
        choices.enabledIds.flatMap { id ->
            val day = SpecialDays.byId.getValue(id)
            day.occurrences(y, calendar.count, calendar.adjustmentDays).map { it to day }
        }
    }.filter { (date, _) -> date.plusDays(-1) in today..through }
    val notices = occurrences.groupBy { it.first.plusDays(-1) }.mapNotNull { (date, entries) ->
        val utc = localNoon(date, zone, clock)
        // A late opt-in never generates a catch-up notice: wait for the next selected occurrence.
        if (utc <= now && (!includeDue || now >= utc + DELIVERY_WINDOW_SECONDS)) return@mapNotNull null
        val details = entries.sortedBy { SpecialDays.idOf(it.second) }.joinToString("\n") { (target, day) ->
            buildString {
                append("${day.name} · ${TimeText.shortDate(target)} ${target.year}.")
                if (day.rule is SpecialDay.Rule.OneOf) append(" " + CalendarNoticesText.oneOfDates)
                day.note?.let { append(" $it.") }
                if (!HijriConverter.isConfirmed(HijriConverter.toHijri(target, calendar.count, calendar.adjustmentDays).date.year, calendar.count)) append(" " + CalendarNoticesText.notConfirmed)
            }
        }
        CalendarNotice("calendar:${date.epochDay}", utc, utc + DELIVERY_WINDOW_SECONDS, date.epochDay, zone,
            CalendarNoticesText.title, CalendarNoticesText.body(details, CalendarNames.countLine(calendar)))
    }.sortedBy { it.utcSeconds }
    return CalendarNoticeOutlook.Planned(notices, through)
}

/** A cold-process rebuild must keep a valid alarm already in flight, while never creating a late opt-in. */
fun pendingCalendarNotices(planned: List<CalendarNotice>, before: List<CalendarNotice>, clock: ZonedClock, now: Long): List<CalendarNotice> =
    planned.filter { it.utcSeconds > now || (it in before && it.mayDeliver(clock, now)) }

// Resolve against the actual zone rules on both sides of the date, rather than freezing today's UTC offset.
private fun localNoon(day: CalendarDay, zone: String, clock: ZonedClock): Long {
    val wall = day.startUtcSeconds + NOON_SECONDS
    val offsets = (-2..2).map { clock.offsetSeconds(zone, wall + it * CalendarDay.SECONDS_PER_DAY) }.distinct()
    return offsets.map { wall - it }.filter { clock.dayAt(zone, it) == day && clock.secondOfDayAt(zone, it) == NOON_SECONDS }
        .minOrNull() ?: error("Cannot resolve local noon on $day in $zone for calendar notices; check the device time-zone rules")
}

private const val NOON_SECONDS = 12 * 60 * 60
const val DELIVERY_WINDOW_SECONDS = 6 * 60 * 60L
