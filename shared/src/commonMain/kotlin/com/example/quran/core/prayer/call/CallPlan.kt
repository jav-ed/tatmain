package com.example.quran.core.prayer.call

import com.example.quran.core.prayer.schedule.FRIDAY
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.times.PrayerTimesUnavailable
import com.example.quran.core.prayer.schedule.UmmAlQuraOutOfRange
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.schedule.secondOfDayAt
import com.example.quran.core.prayer.schedule.timesOf
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.dayAt

/** The days ahead the app sets calls for. More would mean more alarms waiting on the phone for times that a changed place or method would make wrong. */
const val CALL_DAYS = 7

/** Whether a planned call is the reminder before a prayer or the call at its time. */
enum class CallMoment { Reminder, AtPrayer }

/**
 * One call the phone is asked to make: [utcSeconds] is when it is made, and the rest is what it tells. [prayerUtcSeconds] is the time of the prayer itself and [secondOfDay] the
 * same time on the wall of the place, so the words need no clock of their own. [minutesBefore] is 0 for the call at the prayer and the reader's choice for a reminder.
 */
data class PlannedCall(
    val utcSeconds: Long,
    val prayer: Prayer,
    val moment: CallMoment,
    val minutesBefore: Int,
    val prayerUtcSeconds: Long,
    val secondOfDay: Int,
    val friday: Boolean,
    val placeName: String,
    val voiceId: String? = null,
    val volume: com.example.quran.core.prayer.adhan.AdhanVolume = com.example.quran.core.prayer.adhan.AdhanVolume.Alarm,
) {
    /** The same call has the same id whenever the plan is made again, which is how the phone replaces a call instead of doubling it. */
    val id: String get() = "$prayerUtcSeconds-${prayer.name}-${moment.name}"
}

/** What the plan of the calls is for the reader's choices. */
sealed interface CallOutlook {
    /** The reader turned a call on, and the place or the method that the times need is missing: the page asks, nothing is guessed. */
    data class NotSet(val needsPlace: Boolean, val needsMethod: Boolean) : CallOutlook

    /** No call is on, so there is nothing to set. */
    data object NothingOn : CallOutlook

    /** The calls to set, the first one first. [daysWithoutTimes] are days of the window that the sun and the rules give no times for: no call is made for them, and the page says so. */
    data class Planned(val calls: List<PlannedCall>, val daysWithoutTimes: List<CalendarDay>) : CallOutlook
}

/**
 * The calls for the next [days] days from the moment [nowUtcSeconds]: for each prayer that is on, the call at its time and, if the reader chose minutes, the reminder before it.
 * Pure, like the times themselves: the same inputs give the same plan. A moment that has passed is never in it (a call is never made late: if the phone was off, the app says
 * nothing about it afterwards), and a day without times is named in [CallOutlook.Planned.daysWithoutTimes] and skipped, never filled with a made up time.
 */
fun callPlan(prayer: PrayerSettings, calls: CallSettings, clock: ZonedClock, nowUtcSeconds: Long = clock.nowUtcSeconds(), days: Int = CALL_DAYS): CallOutlook {
    require(days > 0) { "A plan covers at least one day, $days was given" }
    if (!calls.anyOn) return CallOutlook.NothingOn
    val place = prayer.place
    val method = prayer.method
    if (place == null || method == null) return CallOutlook.NotSet(needsPlace = place == null, needsMethod = method == null)

    val first = clock.dayAt(place.zoneId, nowUtcSeconds)
    val planned = mutableListOf<PlannedCall>()
    val without = mutableListOf<CalendarDay>()
    for (offset in 0 until days) {
        val day = first.plusDays(offset)
        val times = try {
            timesOf(prayer, method, place.coordinates, day).times
        } catch (stop: PrayerTimesUnavailable) {
            without += day
            continue
        } catch (stop: UmmAlQuraOutOfRange) {
            without += day
            continue
        }
        for (called in CallSettings.CALLED.filter { calls.kindOf(it) != CallKind.Off }) {
            val at = times.timeForPrayer(called)!!
            fun call(moment: CallMoment, minutes: Int) = PlannedCall(at - minutes * SECONDS_PER_MINUTE, called, moment, minutes, at, secondOfDayAt(clock, place.zoneId, at), day.dayOfWeek == FRIDAY, place.name,
                voiceId = calls.voiceIds[called].takeIf { moment == CallMoment.AtPrayer && calls.kindOf(called) == CallKind.Adhan }, volume = calls.volume)
            if (calls.reminderMinutes > 0) planned += call(CallMoment.Reminder, calls.reminderMinutes)
            planned += call(CallMoment.AtPrayer, 0)
        }
    }
    return CallOutlook.Planned(planned.filter { it.utcSeconds > nowUtcSeconds }.sortedBy { it.utcSeconds }, without)
}

private const val SECONDS_PER_MINUTE = 60L
