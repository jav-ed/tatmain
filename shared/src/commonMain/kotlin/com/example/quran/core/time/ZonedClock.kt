package com.example.quran.core.time

/**
 * What the prayer times need from the phone about time: the moment it is now, how far a time zone is ahead of UTC at a moment (by the zone's own rules, daylight
 * saving included), and the zone the phone is in. A platform brings it ([deviceZonedClock]) and a test or a tool hands in its own, so the time zone is never guessed
 * from a number: a zone that does not exist is a hard error with its name in the message, never UTC (Project_Manag/Docs/Azan/Prayer_Times/location_And_Privacy.md).
 */
interface ZonedClock {
    /** The moment it is now, in whole seconds since 1970-01-01T00:00:00Z. */
    fun nowUtcSeconds(): Long

    /** Whether the zone is one the platform knows, by its name in the time zone database (for example Asia/Riyadh). */
    fun isKnown(zoneId: String): Boolean

    /** How many seconds the clocks of [zoneId] are ahead of UTC at [utcSeconds]. A zone the platform does not know stops with a message. */
    fun offsetSeconds(zoneId: String, utcSeconds: Long): Int

    /** The zone the phone itself is set to. */
    val deviceZoneId: String
}

/** The wall date in [zoneId] at the moment [utcSeconds]. */
fun ZonedClock.dayAt(zoneId: String, utcSeconds: Long): CalendarDay = CalendarDay.fromUtcSeconds(utcSeconds, offsetSeconds(zoneId, utcSeconds))

/**
 * The moment the day after [day] begins on the wall of [zoneId], seen from [nowUtcSeconds]: the time when a widget's date stops being true. The offset is asked twice, so a
 * clock change between now and that midnight (summer time) still lands on the wall's midnight.
 */
fun ZonedClock.midnightAfter(day: CalendarDay, zoneId: String, nowUtcSeconds: Long): Long {
    val wall = day.plusDays(1).startUtcSeconds
    val guess = wall - offsetSeconds(zoneId, nowUtcSeconds)
    return wall - offsetSeconds(zoneId, guess)
}

/** The seconds since midnight on the wall of [zoneId] at the moment [utcSeconds]. */
fun ZonedClock.secondOfDayAt(zoneId: String, utcSeconds: Long): Int = (utcSeconds + offsetSeconds(zoneId, utcSeconds)).mod(CalendarDay.SECONDS_PER_DAY).toInt()

/** The message of a zone that does not exist, one wording for every platform. */
fun unknownZoneMessage(zoneId: String): String = "The time zone '$zoneId' is not in the time zone database of this phone. A zone is named like Asia/Riyadh or Europe/London."

/** The clock of this phone: its own time, its own zone and the time zone database of the platform. */
expect fun deviceZonedClock(): ZonedClock
