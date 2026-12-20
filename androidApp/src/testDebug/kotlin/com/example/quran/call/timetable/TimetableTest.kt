package com.example.quran.call.timetable

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.feature.prayer.widget.PrayerWidgetState
import com.example.quran.feature.prayer.widget.prayerWidgetState
import com.example.quran.widget.design.samplePlace
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class TimetableTest {
    private val now = Instant.parse("2026-12-18T08:00:00Z").epochSecond
    private val clock = JavaZonedClock { now }
    private val settings = PrayerSettings(place = samplePlace)
    private val times by lazy { (prayerOutlook(settings, clock, now) as PrayerOutlook.Ready).times }
    private val app: Context get() = RuntimeEnvironment.getApplication()
    private val defaults = TimetableChoices()

    private fun plan(at: Long, choices: TimetableChoices = defaults, twelve: Boolean = false): TimetablePlan {
        val place = if (twelve) settings.copy(clock = ClockStyle.Hours12) else settings
        return TimetablePlan(prayerWidgetState(place, CalendarSettings(), clock, at) as PrayerWidgetState.Ready, choices)
    }

    @Test fun sunriseEndsFajrAndIsNeverAHighlightedPrayer() {
        assertNull(plan(times.first().utcSeconds - 1).current)
        val dawn = plan(times.first().utcSeconds)
        assertEquals("Fajr", dawn.current?.name)
        assertEquals(times[1].utcSeconds, dawn.redrawAtUtcSeconds)
        assertEquals("Jumu'ah", dawn.next.name)
        assertNull(plan(times[1].utcSeconds).selected)
        val noon = plan(times[2].utcSeconds)
        assertEquals("Jumu'ah", noon.current?.name)
        assertEquals("Asr", noon.next.name)
    }

    @Test fun afterIshaDoesNotMarkTodaysFajrAsTomorrow() {
        val at = times.last().utcSeconds
        assertEquals("Isha", plan(at).selected?.name)
        val tomorrow = plan(at, defaults.copy(highlight = Highlight.Next), twelve = true)
        assertTrue(tomorrow.showTomorrow)
        assertFalse(plan(at).showTomorrow)
        assertNull(tomorrow.selected?.index)
        assertEquals("Tomorrow", tomorrow.selected?.label)
        assertTrue(tomorrow.next.clock.endsWith(" AM"))
        assertTrue(tomorrow.redrawAtUtcSeconds < tomorrow.following.utcSeconds)
    }

    @Test fun unchangedScheduleKeepsTheSameFaceUntilTheNextBoundary() {
        val today = plan(times[4].utcSeconds)
        assertEquals(today, plan(times[4].utcSeconds + 1))
        assertNotEquals(today, plan(today.redrawAtUtcSeconds))
        val evening = plan(times.last().utcSeconds)
        val midnight = plan(evening.redrawAtUtcSeconds)
        assertNotEquals(evening.date, midnight.date)
        assertEquals(evening.next.clock, midnight.next.clock)
        assertEquals(0, midnight.next.index)
    }

    @Test fun independentChoicesAndDismissalSurviveRestart() {
        val store = TimetableStore(app)
        assertEquals(defaults, store.load())
        assertFalse(defaults.enabled)
        assertEquals(TimetableDesign.AllSix, defaults.design)
        assertEquals(Highlight.Current, defaults.highlight)
        assertEquals(Visibility.Always, defaults.visibility)
        val always = defaults.copy(enabled = true)
        assertTrue(always.visible { true })
        val one = always.copy(design = TimetableDesign.Horizon, visibility = Visibility.Alternate, highlight = Highlight.Next)
        assertFalse(one.visible { true })
        assertTrue(one.visible { false })
        store.save(one)
        store.dismissed = 87L
        val reopened = TimetableStore(app)
        assertEquals(one, reopened.load())
        assertEquals(87L, reopened.dismissed)
        reopened.save(always)
        assertEquals(-1L, store.dismissed)
    }

    @Test fun deniedNotificationAccessDoesNotCreateAChannel() {
        val manager = checkNotNull(app.getSystemService(NotificationManager::class.java))
        org.robolectric.Shadows.shadowOf(manager).setNotificationsEnabled(false)
        assertEquals(TimetableIssue.Notifications, TimetableNotification(app).issue())
        assertNull(manager.getNotificationChannel(TimetableNotification.CHANNEL))
    }

    @Test fun allDesignsUseOneQuietNoticeAndTheWidgetClock() {
        val notices = TimetableNotification(app)
        assertNull(notices.issue())
        val manager = checkNotNull(app.getSystemService(NotificationManager::class.java))
        assertNull(manager.getNotificationChannel(TimetableNotification.CHANNEL).sound)
        for (design in TimetableDesign.entries) {
            val result = plan(times[4].utcSeconds, defaults.copy(enabled = true, design = design))
            val n = notices.build(result)
            assertTrue(n.flags and Notification.FLAG_ONGOING_EVENT != 0)
            assertNotNull(n.contentIntent)
            assertNotNull(n.deleteIntent)
            assertNull(n.fullScreenIntent)
            assertTrue(n.extras.getString(Notification.EXTRA_TEXT)!!.contains(result.times[4].clock))
            notices.show(result)
            assertEquals(1, manager.activeNotifications.count { it.tag == TimetableNotification.CHANNEL })
            val large = notices.drawing.draw(result, true, false, 320, 2f)
            val small = notices.drawing.draw(result, false, false, 320, 2f)
            assertTrue(large.byteCount + small.byteCount in 1..2400000)
        }
        notices.clear()
        assertTrue(manager.activeNotifications.none { it.tag == TimetableNotification.CHANNEL })
    }
}
