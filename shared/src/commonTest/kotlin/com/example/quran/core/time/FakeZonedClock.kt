package com.example.quran.core.time

/**
 * A clock for tests: the moment is [now], and a zone is a fixed number of seconds ahead of UTC (no daylight saving, which the tests that need it take from the real
 * Java clock). A zone that is not in [offsets] stops with the message of every platform, so a test cannot drift into UTC by a typo.
 */
class FakeZonedClock(var now: Long, private val offsets: Map<String, Int> = mapOf("Asia/Riyadh" to 3 * 3600, "Europe/London" to 3600, "Arctic/Longyearbyen" to 2 * 3600, "UTC" to 0), override val deviceZoneId: String = "UTC") : ZonedClock {
    override fun nowUtcSeconds(): Long = now

    override fun isKnown(zoneId: String): Boolean = zoneId in offsets

    override fun offsetSeconds(zoneId: String, utcSeconds: Long): Int = offsets[zoneId] ?: error(unknownZoneMessage(zoneId))
}
