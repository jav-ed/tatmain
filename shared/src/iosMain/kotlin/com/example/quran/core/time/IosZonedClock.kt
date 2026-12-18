package com.example.quran.core.time

import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeZoneWithName

/**
 * The clock of an iPhone: the moment from Kotlin's clock and the time zones of Foundation. `NSTimeZone.timeZoneWithName` answers null for a name it does not know,
 * so a wrong name stops with the message of every platform. It compiles on Linux (Project_Manag/Docs/Setup/Ios) but has not run yet, so the first run on the iPhone checks it.
 */
class IosZonedClock : ZonedClock {
    override fun nowUtcSeconds(): Long = kotlin.time.Clock.System.now().epochSeconds

    override fun isKnown(zoneId: String): Boolean = NSTimeZone.timeZoneWithName(zoneId) != null

    override fun offsetSeconds(zoneId: String, utcSeconds: Long): Int {
        val zone = requireNotNull(NSTimeZone.timeZoneWithName(zoneId)) { unknownZoneMessage(zoneId) }
        return zone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(utcSeconds.toDouble())).toInt()
    }

    override val deviceZoneId: String get() = NSTimeZone.localTimeZone.name
}

actual fun deviceZonedClock(): ZonedClock = IosZonedClock()
