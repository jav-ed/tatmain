package com.example.quran.call.countdown

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.PowerManager
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.widget.design.samplePlace
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class CountdownTest {
    private val now = Instant.parse("2026-12-18T08:00:00Z").epochSecond
    private val clock = JavaZonedClock { now }
    private val place = PrayerSettings(place = samplePlace)
    private val defaults = CountdownChoices()

    @Test fun onlyChosenPrayersUseTheRealClock() {
        assertFalse(defaults.enabled)
        assertEquals(CountdownStyle.Progress, defaults.style)
        assertEquals(15, defaults.minutes)
        assertNull(nextWindow(PrayerSettings(), clock, now, defaults))
        assertNull(nextWindow(place, clock, now, defaults.copy(prayers = emptySet())))
        val friday = checkNotNull(nextWindow(place, clock, now, defaults))
        assertEquals("Jumu'ah", friday.name)
        assertTrue(friday.following!!.startsWith("Asr at "))
        val chosen = defaults.copy(prayers = setOf(Prayer.ASR), minutes = 5)
        val afternoon = checkNotNull(nextWindow(place.copy(clock = ClockStyle.Hours12), clock, now, chosen))
        assertEquals("Asr", afternoon.name)
        assertTrue(afternoon.time.endsWith(" PM"))
        assertEquals(300, afternoon.duration)
        val unpinned = nextWindow(place, clock, now, defaults, friday.id)
        assertEquals(afternoon.end, unpinned!!.end)
        assertEquals(afternoon.end, nextWindow(place, clock, friday.end, defaults)!!.end)
    }

    @Test fun boundariesAndUpdates() {
        val window = checkNotNull(nextWindow(place, clock, now, defaults))
        assertFalse(window.active(window.start - 1))
        assertTrue(window.active(window.start))
        assertFalse(window.active(window.end))
        for (style in CountdownStyle.entries) {
            assertEquals(window.start, window.nextUpdate(now, style))
            assertEquals(window.end, window.nextUpdate(window.end-1, style))
        }
        assertEquals(window.start+60, window.nextUpdate(window.start+22, CountdownStyle.Progress))
        assertEquals(window.end, window.nextUpdate(window.start, CountdownStyle.Timer))
    }

    @Test fun adjustedFajrRollsOverWithoutCountingSunrise() {
        val fajr = defaults.copy(prayers = setOf(Prayer.FAJR))
        val morning = checkNotNull(nextWindow(place, clock, now, fajr))
        assertTrue(morning.startLabel.startsWith("tomorrow at "))
        assertTrue(morning.following!!.startsWith("Dhuhr at "))
        val adjusted = place.copy(adjustments = place.adjustments.copy(fajr = 7))
        for (minutes in CountdownChoices.windows) {
            val next = checkNotNull(nextWindow(adjusted, clock, now, fajr.copy(minutes = minutes)))
            assertEquals(morning.end + 7 * 60, next.end)
            assertEquals(next.end - minutes * 60, next.start)
        }
        val followingDay = checkNotNull(nextWindow(place, clock, morning.start, fajr, morning.id))
        assertEquals("Fajr", followingDay.name)
        assertTrue(followingDay.start > morning.end)
    }

    @Test fun progressUsesSecondsOnlyInTheLastMinute() {
        val notices = CountdownNotification(RuntimeEnvironment.getApplication())
        val window = checkNotNull(nextWindow(place, clock, now, defaults))
        fun remaining(ms: Long) = notices.build(window, CountdownStyle.Progress, window.end * 1000 - ms)
        assertEquals("2 min", remaining(60_001).shortCriticalText)
        assertNull(remaining(60_000).shortCriticalText)
        assertTrue(remaining(60_000).extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertEquals(1L, remaining(1).timeoutAfter)
        assertThrows(IllegalStateException::class.java) { remaining(0) }
        assertThrows(IllegalStateException::class.java) { remaining(window.duration * 1000L + 1) }
    }

    @Test fun idleSlotsProtectBothSidesOfEveryReminderAndCall() {
        val start = now + 900
        assertTrue(mayUseIdleSlot(start, emptyList()))
        assertTrue(mayUseIdleSlot(start, listOf(start - 600, start + 600)))
        for (gap in listOf(-599, -300, 0, 300, 599)) {
            assertFalse(mayUseIdleSlot(start, listOf(start - 1200, start + gap, start + 1200)))
        }
    }

    @Test fun powerSavingLetsAndroidKeepTimeEvenWhenRedrawsAreDeferred() {
        val app = RuntimeEnvironment.getApplication()
        val power = shadowOf(checkNotNull(app.getSystemService(PowerManager::class.java)))
        power.setIsPowerSaveMode(true)
        val window = checkNotNull(nextWindow(place, clock, now, defaults))
        val notice = CountdownNotification(app).build(window, CountdownStyle.Progress, (window.end - 582) * 1000)
        assertTrue(notice.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertTrue(notice.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))
        assertNull(notice.shortCriticalText)
        assertEquals(582000L, notice.timeoutAfter)
    }

    @Test fun roundTripAndPromotableStyles() {
        val app = RuntimeEnvironment.getApplication()
        val store = CountdownStore(app)
        val window = checkNotNull(nextWindow(place, clock, now, defaults))
        val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notices = CountdownNotification(app)
        notices.issue(window, defaults.style)
        for (style in CountdownStyle.entries) {
            val choices = defaults.copy(style = style, enabled = true, prayers = setOf(Prayer.MAGHRIB))
            store.save(choices)
            assertEquals(choices, store.load())
            val time = (window.end - 582) * 1000
            val built = notices.build(window, style, time)
            assertFalse(built.extras.getBoolean(Notification.EXTRA_COLORIZED))
            assertTrue(built.flags and Notification.FLAG_ONGOING_EVENT != 0)
            assertEquals(built.hasPromotableCharacteristics(), notices.show(window, style, time))
            assertEquals(built.hasPromotableCharacteristics(), manager.activeNotifications.any { it.tag == CountdownNotification.CHANNEL })
            assertEquals(582000L, built.timeoutAfter)
            assertEquals(window.end*1000, built.`when`)
            assertEquals("Unpin", built.actions.last().title.toString())
            assertNotNull(built.deleteIntent)
            assertEquals(style != CountdownStyle.Progress, built.extras.getBoolean(Notification.EXTRA_SHOW_WHEN))
            when (style) {
                CountdownStyle.Progress -> {
                    assertEquals("10 minutes left", built.extras.getString(Notification.EXTRA_TEXT))
                    assertEquals("10 min", built.shortCriticalText)
                }
                CountdownStyle.Timer -> assertNull(built.shortCriticalText)
                CountdownStyle.PrayerTime -> assertEquals(window.time, built.shortCriticalText)
            }
            assertTrue(built.extras.getBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING))
            val last = notices.build(window, style, (window.end-40)*1000)
            assertTrue(last.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
            notices.clear()
            assertTrue(manager.activeNotifications.none { it.tag == CountdownNotification.CHANNEL })
        }
    }
}
