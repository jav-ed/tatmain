package com.example.quran.core.prayer.call

import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.adhan.AdhanVolume
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.FakeZonedClock
import com.example.quran.feature.prayer.call.CallWords
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Benefit 9/10: the wrong prayer, reminder or restored choice must never start an unintended voice. Execution remains paused. */
class AdhanChoicesTest {
    @Test
    fun eachPrayerKeepsItsVoiceAndAnExplicitQuietChoiceClearsIt() {
        val chosen = CallSettings().withVoice(Prayer.DHUHR, "first").withVoice(Prayer.ASR, "second")
        val off = chosen.withEnabled(Prayer.DHUHR, false)
        assertEquals(CallKind.Off, off.kindOf(Prayer.DHUHR))
        assertEquals("first", off.withEnabled(Prayer.DHUHR, true).voiceIds[Prayer.DHUHR])
        val quiet = chosen.with(Prayer.DHUHR, CallKind.Notice)
        assertTrue(Prayer.DHUHR !in quiet.voiceIds)
        assertEquals(CallKind.Notice, quiet.withEnabled(Prayer.DHUHR, false).withEnabled(Prayer.DHUHR, true).kindOf(Prayer.DHUHR))
        assertEquals("second", quiet.voiceIds[Prayer.ASR])
    }

    @Test
    fun unsupportedPrayersAndMissingVoiceContractsRefuseSound() {
        assertFailsWith<IllegalArgumentException> { CallSettings().withVoice(Prayer.SUNRISE, "ordinary") }
        assertFailsWith<IllegalArgumentException> { CallSettings().with(Prayer.ASR, CallKind.Adhan) }
        assertFailsWith<IllegalArgumentException> { CallNotice("wrong", 0, "Reminder", "", true, "ordinary") }
    }

    @Test
    fun scheduledVoicesStayOnTheirPrayerAndNeverEnterReminders() {
        val now = CalendarDay(2026, 10, 12).startUtcSeconds
        val prayer = PrayerSettings(place = PrayerPlace("Example", null, Coordinates(21.4225, 39.8262), "Asia/Riyadh"), method = CalculationMethod.MuslimWorldLeague)
        val settings = CallSettings(reminderMinutes = 10, volume = AdhanVolume.Media).withVoice(Prayer.DHUHR, "first").withVoice(Prayer.ASR, "second").with(Prayer.ISHA, CallKind.Notice)
        val plan = assertIs<CallOutlook.Planned>(callPlan(prayer, settings, FakeZonedClock(0), now, days = 2))
        assertTrue(plan.calls.isNotEmpty())
        plan.calls.forEach { call ->
            val expected = if (call.moment == CallMoment.Reminder) null else settings.voiceIds[call.prayer]
            assertEquals(expected, call.voiceId)
            assertEquals(expected, CallWords.notice(call, prayer.clock).voiceId)
            assertEquals(AdhanVolume.Media, call.volume)
        }
    }
}
