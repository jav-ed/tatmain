package com.example.quran.core.calendar.notices

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.SpecialDays
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.CalendarDay
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.dayAt
import com.example.quran.core.time.secondOfDayAt
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Benefit 9/10: guards source alternatives, DST and cold-receiver races that can lose or misdate reminders. */
class CalendarNoticeTest {
    private val start = CalendarDay(2026, 1, 1).startUtcSeconds
    private val settings = CalendarSettings(count = HijriCount.TabularCivil)
    private fun clock(zone: String = "Europe/Berlin", now: Long = start) = object : ZonedClock by JavaZonedClock({ now }) {
        override val deviceZoneId = zone
    }
    private fun plan(ids: Set<String> = SpecialDays.byId.keys, calendar: CalendarSettings = settings): CalendarNoticeOutlook.Planned =
        calendarNoticePlan(calendar, CalendarNoticeSettings(ids), clock()) as CalendarNoticeOutlook.Planned

    @Test
    // A JUnit 4 test method must return void: without <Unit> the block returned the exception of the last assertion and the class could not even be started.
    fun nothingIsSelectedForAnOlderInstallationAndTheNewKeyDoesNotOverwriteCalendarChoices() = runBlocking<Unit> {
        val file = File.createTempFile("calendar-notices", ".preferences_pb").apply { delete(); deleteOnExit() }
        val data = PreferenceDataStoreFactory.create(produceFile = { file })
        val store = SettingsStore(data)
        store.calendar.save(settings)
        assertEquals(CalendarNoticeSettings(), store.calendarNotices.load())
        store.calendarNotices.save(CalendarNoticeSettings(setOf("fitr", "miraj")))
        store.calendar.save(settings.copy(adjustmentDays = 1))
        assertEquals(setOf("fitr", "miraj"), store.calendarNotices.load().enabledIds)
        data.edit { it[stringSetPreferencesKey("calendar_notice_days_v1")] = setOf("unknown") }
        assertFailsWith<IllegalArgumentException> { store.calendarNotices.load() }
    }

    @Test
    fun everyReminderUsesTheOffsetAtItsOwnNoonIncludingBothSidesOfDaylightSaving() {
        val notices = plan().notices
        assertTrue(notices.isNotEmpty())
        assertTrue(notices.map { clock().offsetSeconds(clock().deviceZoneId, it.utcSeconds) }.distinct().size > 1)
        notices.forEach {
            assertEquals(12 * 60 * 60, clock().secondOfDayAt(it.zoneId, it.utcSeconds))
            assertEquals(it.day, clock().dayAt(it.zoneId, it.utcSeconds).epochDay)
            assertTrue(it.utcSeconds > start)
        }
    }

    @Test
    fun overlappingChosenDaysShareAnAlarmWithoutLosingEitherName() {
        val notices = plan(setOf("hajj", "arafah", "adha")).notices
        assertEquals(notices.size, notices.map { it.id }.distinct().size)
        val arafah = SpecialDays.byId.getValue("arafah").name
        val hajj = SpecialDays.byId.getValue("hajj").name
        assertTrue(notices.any { arafah in it.text && hajj in it.text })
    }

    @Test
    fun aDisputedSourceKeepsBothCandidateDatesAndItsNote() {
        val notices = plan(setOf("miraj")).notices
        assertTrue(notices.size >= 2)
        assertTrue(notices.all { "One of the source's possible dates" in it.text && SpecialDays.byId.getValue("miraj").note!! in it.text })
    }

    @Test
    fun theReadersDateAdjustmentMovesTheSameChosenDay() {
        val normal = plan(setOf("fitr")).notices.first()
        val adjusted = plan(setOf("fitr"), settings.copy(adjustmentDays = 1)).notices.first()
        assertEquals(normal.day - 1, adjusted.day)
    }

    @Test
    fun aColdRebuildKeepsAnAlarmInFlightButDoesNotCreateALateOptInOrReviveADeliveredOne() {
        val notice = plan(setOf("fitr")).notices.first()
        val now = notice.utcSeconds + 30
        val currentClock = clock(now = now)
        assertEquals(listOf(notice), pendingCalendarNotices(listOf(notice), listOf(notice), currentClock, now))
        assertTrue(pendingCalendarNotices(listOf(notice), emptyList(), currentClock, now).isEmpty())
        assertTrue(pendingCalendarNotices(listOf(notice), listOf(notice.copy(text = "An older plan")), currentClock, now).isEmpty())
        assertFalse(notice.mayDeliver(clock("Asia/Riyadh", now), now))
        assertFalse(notice.mayDeliver(currentClock, notice.expiresUtcSeconds))
    }

    @Test
    fun emptyChoicesAndAnUnavailableCountNeverInventDates() {
        assertEquals(CalendarNoticeOutlook.Off, calendarNoticePlan(settings, CalendarNoticeSettings(), clock()))
        assertEquals(CalendarNoticeOutlook.OutsideCount, calendarNoticePlan(CalendarSettings(), CalendarNoticeSettings(setOf("fitr")), clock(now = CalendarDay(1800, 1, 1).startUtcSeconds)))
    }
}
