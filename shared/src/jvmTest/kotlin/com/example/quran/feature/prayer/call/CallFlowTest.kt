package com.example.quran.feature.prayer.call

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.call.CallKind
import com.example.quran.core.prayer.call.CallPermissions
import com.example.quran.core.prayer.call.CallSettings
import com.example.quran.core.prayer.call.FixedCallScheduler
import com.example.quran.core.notifications.NoticeAnswer
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.place.WorldPlaces
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The call to prayer as a reader meets it: the row on the prayer page, the switches, the reminder, and every state of what the phone allows. The scheduler is a fixed one that
 * remembers what it was told, so a test reads which notices were set and which settings pages were opened. The notices themselves (what the phone shows) are proven in the core
 * tests and on the phone.
 */
@OptIn(ExperimentalTestApi::class)
class CallFlowTest : FlowTest() {
    // Friday 9 October 2026 at 12:30 UTC, 15:30 in Makkah, as in the prayer flow tests.
    private val friday = JavaZonedClock(now = { Instant.parse("2026-10-09T12:30:00Z").epochSecond })
    private val makkah = PrayerSettings(place = runBlocking { WorldPlaces.load() }.search("makkah").single(), method = CalculationMethod.UmmAlQura)

    private fun storeWith(calls: CallSettings = CallSettings()): SettingsStore = newStore().also { runBlocking { it.prayer.save(makkah); it.call.save(calls) } }

    private fun SettingsStore.savedCalls(): CallSettings = runBlocking { call.load() }

    private val everything = CallPermissions(noticesAllowed = true, exactAlarmsAllowed = true)

    @Test
    fun callsOffNeverPromptEvenWhenAllAccessIsMissing() {
        runApp(storeWith(), startRoutes = parseStartRoute("prayer"), ready = "The month",
            zonedClock = friday, callScheduler = FixedCallScheduler(CallPermissions(false, false, false))) {
            assertMissing("Review")
            assertMissing("Prayer calls are paused")
            assertShown("Off")
        }
    }

    @Test
    fun turningAPrayerOnSetsTheNextSevenDaysAndTurningItOffTakesThemAway() {
        val scheduler = FixedCallScheduler(everything)
        runApp(storeWith(), startRoutes = parseStartRoute("prayer:call"), ready = "Prayers", zonedClock = friday, callScheduler = scheduler) {
            assertShown(CallPageWords.INTRO)
            assertEquals(emptyList(), scheduler.set, "nothing is set before a call is turned on")

            onNodeWithText("Asr").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { scheduler.set.isNotEmpty() }
            assertTrue(scheduler.set.all { it.title.startsWith("Asr") }, "only the prayer that is on gets a notice: ${scheduler.set.map { it.title }}")
            assertTrue(scheduler.set.size in 6..7, "one Asr for each of the next days, today's has passed: ${scheduler.set.size}")
            assertShown("Next: Asr", substring = true)

            onNodeWithText("Asr").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { scheduler.set.isEmpty() }
        }
    }

    @Test
    fun whenTheReaderRefusesNoticesThePageSaysSoAndOffersTheQuestionAgain() {
        val scheduler = FixedCallScheduler(CallPermissions(noticesAllowed = false, exactAlarmsAllowed = true), askAnswer = NoticeAnswer.Denied)
        runApp(storeWith(), startRoutes = parseStartRoute("prayer:call"), ready = "Prayers", zonedClock = friday, callScheduler = scheduler) {
            onNodeWithText("Asr").performClick()
            assertShown("Your choices are saved. Allow notifications", substring = true)
            assertShown("Allow notifications")
            assertEquals(emptyList(), scheduler.set, "nothing is set while the phone shows no notices")
        }
    }

    @Test
    fun withoutExactAlarmsNoCallIsSetInsteadOfALateOne() {
        val scheduler = FixedCallScheduler(CallPermissions(noticesAllowed = true, exactAlarmsAllowed = false))
        runApp(storeWith(CallSettings().with(Prayer.ASR, CallKind.Notice)), startRoutes = parseStartRoute("prayer:call"), ready = "Prayers", zonedClock = friday, callScheduler = scheduler) {
            assertShown("Prayer calls are paused")
            onNodeWithText("Allow alarms").performScrollTo().performClick()
            assertEquals(listOf("exact alarms"), scheduler.settingsOpened)
            assertEquals(emptyList(), scheduler.set, "an inexact call is never set in its place")

            // The reader allows it in the phone's settings and comes back: the page follows and the calls are set.
            scheduler.allow(exactAlarms = true, notices = true)
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { scheduler.set.isNotEmpty() }
            assertMissing("Prayer calls are paused")
        }
    }

    @Test
    fun onlyTheNextActionIsShownAndThePlanStartsAfterBothGrants() {
        val scheduler = FixedCallScheduler(CallPermissions(false, false, false))
        val store = storeWith(CallSettings().with(Prayer.ASR, CallKind.Notice))
        runApp(store, startRoutes = parseStartRoute("prayer:call"), ready = "Prayers", zonedClock = friday, callScheduler = scheduler) {
            assertShown("Prayer calls are paused")
            assertMissing("Allow alarms")
            assertMissing("Open playback settings")
            onNodeWithText("Allow notifications").performClick()
            assertShown("Allow alarms")
            assertMissing("Allow notifications")
            assertTrue(scheduler.set.isEmpty())
            scheduler.allow(exactAlarms = true, notices = true)
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { scheduler.set.isNotEmpty() }
            assertMissing("Prayer calls are paused")
            assertEquals(CallKind.Notice, store.savedCalls().kindOf(Prayer.ASR))
        }
    }
}
