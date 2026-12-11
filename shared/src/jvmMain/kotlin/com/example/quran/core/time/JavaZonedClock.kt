package com.example.quran.core.time

import java.util.TimeZone

/**
 * The clock of a Java platform (the desktop tool and the tests): `System.currentTimeMillis` and the time zone database of the Java runtime. [now] is replaceable so a tool can freeze the moment.
 * The same text is in the other Java source set (androidMain), because the two share no source set below commonMain: change both.
 * `TimeZone.getTimeZone` answers GMT for a name it does not know, which would show wrong times without a word, so the name is checked against the known ones first.
 */
class JavaZonedClock(private val now: () -> Long = { System.currentTimeMillis() / MILLIS_PER_SECOND }) : ZonedClock {
    private val known: Set<String> by lazy { TimeZone.getAvailableIDs().toSet() }

    override fun nowUtcSeconds(): Long = now()

    override fun isKnown(zoneId: String): Boolean = zoneId in known

    override fun offsetSeconds(zoneId: String, utcSeconds: Long): Int {
        require(isKnown(zoneId)) { unknownZoneMessage(zoneId) }
        return TimeZone.getTimeZone(zoneId).getOffset(utcSeconds * MILLIS_PER_SECOND) / MILLIS_PER_SECOND.toInt()
    }

    override val deviceZoneId: String get() = TimeZone.getDefault().id

    private companion object {
        const val MILLIS_PER_SECOND = 1000L
    }
}

actual fun deviceZonedClock(): ZonedClock = JavaZonedClock()
