package com.example.quran.feature.prayer.call

import com.example.quran.core.prayer.call.CallMoment
import com.example.quran.core.prayer.call.CallOutlook
import com.example.quran.core.prayer.call.PlannedCall
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.time.JavaZonedClock
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReminderTimelineTest {
    private val clock = JavaZonedClock()
    private fun plan(vararg calls: PlannedCall) = CallOutlook.Planned(calls.toList(), emptyList())
    private fun seconds(iso: String) = Instant.parse(iso).epochSecond

    @Test
    fun noMarkerWithoutAnUpcomingReminder() {
        assertNull(CallOutlook.NotSet.reminderPreview(clock, null, 0, true))
        assertNull(CallOutlook.NothingOn.reminderPreview(clock, null, 0, true))
        assertNull(plan().reminderPreview(clock, "UTC", 0, true))
        val atPrayer = PlannedCall(3600, Prayer.FAJR, CallMoment.AtPrayer, 0, 3600, 3600, false, "London")
        assertNull(plan(atPrayer).reminderPreview(clock, "UTC", 0, true))
    }

    @Test
    fun anEarlierCallWithoutAReminderIsSkippedAndMidnightIsExplicit() {
        val earlier = PlannedCall(80000, Prayer.MAGHRIB, CallMoment.AtPrayer, 0, 80000, 80000, false, "London")
        val reminder = PlannedCall(86100, Prayer.ISHA, CallMoment.Reminder, 15, 87000, 600, false, "London")
        assertEquals(ReminderPreview(15, "11:55 PM", "Isha", "Tomorrow 12:10 AM"),
            plan(earlier, reminder).reminderPreview(clock, "UTC", 79000, false))
    }

    @Test
    fun springClockChangeUsesEachInstantsOffset() {
        val at = seconds("2026-03-29T01:05:00Z")
        val reminder = PlannedCall(at - 900, Prayer.FAJR, CallMoment.Reminder, 15, at, 11100, false, "Berlin")
        assertEquals(ReminderPreview(15, "01:50", "Fajr", "03:05"),
            plan(reminder).reminderPreview(clock, "Europe/Berlin", at - 3600, true))
    }
}
