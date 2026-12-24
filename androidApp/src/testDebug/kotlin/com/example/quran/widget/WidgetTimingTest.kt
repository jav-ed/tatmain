package com.example.quran.widget

import android.app.Application
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.data.QuranRepository
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.core.time.ZonedClock
import com.example.quran.core.time.deviceZonedClock
import com.example.quran.feature.calendar.widget.dateWidgetState
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.feature.prayer.widget.prayerWidgetState
import com.example.quran.widget.appearance.Appearance
import com.example.quran.widget.design.drawing.WidgetDrawing
import com.example.quran.widget.design.sampleData
import com.example.quran.widget.design.samplePlace
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class)
class WidgetTimingTest {
    @Test
    fun inexactRedrawKeepsTheTimeWithoutStartingATimer() = runBlocking {
        val renderer = WidgetDrawing(RuntimeEnvironment.getApplication())
        val data = sampleData(QuranRepository().loadMetadata(), now = seconds("2026-12-19T10:00:00Z"))
        val next = (data.prayer as PrayerWidgetState.Ready).next
        for (kind in listOf(WidgetKind.Prayer, WidgetKind.Next)) {
            suspend fun face(exact: Boolean, enabled: Boolean) = renderer.render(kind, data.copy(exactRedraw = exact),
                Appearance.initial(kind).copy(countdown = enabled), 360f, 183f, true, 1f, 1f)
            val fixed = face(false, true)
            assertTrue(fixed.description.contains(next.clock))
            assertNull(fixed.timer)
            assertNull(face(true, false).timer)
            assertEquals(next.utcSeconds, face(true, true).timer?.target)
        }
    }

    @Test
    fun localMidnightUsesTheNewZoneAndDaylightSavingOffset() {
        val clock = deviceZonedClock()
        fun day(zone: String, now: String) = dateWidgetState(CalendarSettings(),
            object : ZonedClock by clock { override val deviceZoneId = zone }, seconds(now))
        val before = day("Europe/Berlin", "2026-03-28T22:59:59Z")
        val after = day("Europe/Berlin", "2026-03-28T23:00:00Z")
        assertNotEquals(before.date.lead, after.date.lead)
        assertEquals(seconds("2026-03-28T23:00:00Z"), before.redrawAtUtcSeconds)
        assertEquals(seconds("2026-03-29T22:00:00Z"), after.redrawAtUtcSeconds)
        val moved = day("America/New_York", "2026-03-28T23:00:00Z")
        assertEquals(before.date.lead, moved.date.lead)
        assertEquals(seconds("2026-03-29T04:00:00Z"), moved.redrawAtUtcSeconds)
    }

    // Every night of a year, with both changes of the clock: the last second of a day says "Fajr tomorrow", and the drawing that is due at midnight has the new date with the same Fajr as its own.
    @Test
    fun atMidnightThePrayerWidgetsShowTheNewDay() {
        val clock = JavaZonedClock { 0 }
        val zone = ZoneId.of(samplePlace.zoneId)
        fun face(at: Long) = prayerWidgetState(PrayerSettings(place = samplePlace), CalendarSettings(), clock, at) as PrayerWidgetState.Ready
        for (day in 1L..366L) {
            val midnight = LocalDate.of(2026, 12, 24).plusDays(day).atStartOfDay(zone).toEpochSecond()
            val evening = face(midnight - 1)
            assertEquals("Fajr tomorrow", evening.next.heading)
            assertEquals(midnight, evening.redrawAtUtcSeconds)
            val night = face(midnight)
            assertNotEquals(evening.date, night.date)
            assertNotEquals(evening.shortDate, night.shortDate)
            assertEquals("Fajr", night.next.heading)
            assertEquals(evening.next.utcSeconds to evening.next.clock, night.next.utcSeconds to night.next.clock)
            assertTrue(night.times.none { it.passed })
            assertEquals(night.next.clock, night.times.single { it.next }.clock)
            assertEquals(night.next.utcSeconds, night.redrawAtUtcSeconds)
        }
    }

    private fun seconds(iso: String) = Instant.parse(iso).epochSecond
}
