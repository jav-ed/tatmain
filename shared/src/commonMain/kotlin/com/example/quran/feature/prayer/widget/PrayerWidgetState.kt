package com.example.quran.feature.prayer.widget

import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.calendar.dateLines
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.midnightAfter
import com.example.quran.feature.prayer.PrayerNames
import com.example.quran.feature.prayer.PrayerWords

/**
 * The prayer that comes next, in the words and figures the widget shows. [name] is the prayer alone for a large line, [heading] the same with "tomorrow" where it is the Fajr of
 * the next day, and [label] the small word above it. [utcSeconds] lets the platform count down to it on its own, without a redraw each minute.
 */
data class WidgetNextPrayer(val name: String, val heading: String, val label: String, val arabic: String, val clock: String, val utcSeconds: Long, val spoken: String)

/** One of the six times of the day on the widget. [next] marks the prayer that comes next, [passed] a time that has come today. */
data class WidgetTime(val name: String, val arabic: String, val clock: String, val passed: Boolean, val next: Boolean)

/**
 * What a home screen widget of the prayer times shows at one moment, made from the same outlook as the prayer times page, so the widget never says what the page would not.
 * It is plain data and lives in the shared code, so the Android widget draws it now and an iOS widget can draw the same later. [redrawAtUtcSeconds] is the moment the
 * picture stops being true (the next of the six times, or midnight at the place, whichever is first), or null when nothing changes by itself (no place chosen yet).
 */
sealed interface PrayerWidgetState {
    val redrawAtUtcSeconds: Long?

    /** No place is chosen: the widget asks, like the page, and a tap opens the app. [title] names what the widget is for. */
    data class Ask(val title: String, val words: String) : PrayerWidgetState {
        override val redrawAtUtcSeconds: Long? get() = null
    }

    /** The sun and the rules give no times today at [place], or the next prayer is not known: [words] says so, and the widget shows no time it cannot calculate. */
    data class Quiet(val words: String, val place: String, val date: DateLines, override val redrawAtUtcSeconds: Long) : PrayerWidgetState

    data class Ready(
        val next: WidgetNextPrayer,
        val times: List<WidgetTime>,
        /** The date at the place, the calendar the reader put first leading. */
        val date: DateLines,
        val place: String,
        override val redrawAtUtcSeconds: Long,
    ) : PrayerWidgetState
}

/** The widget at the moment [nowUtcSeconds], from the reader's prayer and calendar choices. Pure, like [prayerOutlook] it builds on. */
fun prayerWidgetState(settings: PrayerSettings, calendar: CalendarSettings, clock: ZonedClock, nowUtcSeconds: Long): PrayerWidgetState =
    when (val outlook = prayerOutlook(settings, clock, nowUtcSeconds, calendar)) {
        is PrayerOutlook.NotSet -> PrayerWidgetState.Ask("Prayer times", PrayerWords.CHOOSE_PLACE)
        is PrayerOutlook.Unavailable -> PrayerWidgetState.Quiet(
            // The outlook of a day without times carries no Hijri date, so it is made here, once, as the calendar pages make it.
            "No times at this place today", outlook.place.name, calendar.dateLines(outlook.day, gregorianYear = false),
            clock.midnightAfter(outlook.day, outlook.place.zoneId, nowUtcSeconds),
        )
        is PrayerOutlook.Ready -> readyState(outlook, settings, calendar, clock)
    }

private fun readyState(outlook: PrayerOutlook.Ready, settings: PrayerSettings, calendar: CalendarSettings, clock: ZonedClock): PrayerWidgetState {
    val now = outlook.nowUtcSeconds
    // The Hijri date the outlook made already, so the widget's date is the page's date.
    val date = DateLines.of(outlook.day, outlook.hijri?.date, calendar.lead, gregorianYear = false)
    // Every one of the six times changes the picture (a time is passed, the next one moves on), and so does the new day at the place.
    val midnight = clock.midnightAfter(outlook.day, outlook.place.zoneId, now)
    val redraw = (outlook.times.map { it.utcSeconds }.filter { it > now } + midnight).min()
    val next = outlook.next ?: return PrayerWidgetState.Quiet("The next prayer is not known", outlook.place.name, date, redraw)
    val use24Hours = settings.clock == ClockStyle.Hours24
    val heading = PrayerWords.nextHeading(next.prayer, next.tomorrow, outlook.friday)
    val clockText = TimeText.clockText(next.secondOfDay, use24Hours)
    return PrayerWidgetState.Ready(
        next = WidgetNextPrayer(
            name = PrayerNames.title(next.prayer, friday = outlook.friday && !next.tomorrow),
            heading = heading,
            label = if (next.tomorrow) "Tomorrow" else "Next prayer",
            arabic = PrayerNames.arabic(next.prayer, friday = outlook.friday && !next.tomorrow),
            clock = clockText,
            utcSeconds = next.utcSeconds,
            spoken = "Next prayer: $heading at $clockText",
        ),
        times = outlook.times.map { time ->
            WidgetTime(
                name = PrayerNames.title(time.prayer, friday = outlook.friday && time.prayer == Prayer.DHUHR),
                arabic = PrayerNames.arabic(time.prayer, friday = outlook.friday),
                clock = TimeText.clockText(time.secondOfDay, use24Hours),
                passed = time.utcSeconds <= now,
                next = !next.tomorrow && time.prayer == next.prayer,
            )
        },
        date = date,
        place = outlook.place.name,
        redrawAtUtcSeconds = redraw,
    )
}

// The first moment of the day after [day] on the wall of [zoneId]. The offset is read at the guess, so a change of daylight saving that night is counted.
