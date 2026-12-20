package com.example.quran.feature.prayer.qibla

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.design.feedback.RecordingHaptics
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.FixedPlaceLocator
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.place.LocateProblem
import com.example.quran.core.prayer.place.LocateResult
import com.example.quran.core.prayer.place.LocationSwitches
import com.example.quran.core.prayer.place.PlaceLocator
import com.example.quran.core.prayer.qibla.CompassReading
import com.example.quran.core.prayer.qibla.QiblaCompass
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class QiblaFlowTest : FlowTest() {
    private val berlin = LocateResult.Found(Coordinates(52.52, 13.405), 1500.0)

    @Test fun expiryDoesNotRestartWithANewScreenOrInvalidateANewerFix() {
        val session = QiblaSession()
        session.finishCheck(berlin, 1000)
        val first = assertIs<QiblaSession.Source.Reading>(session.source)
        assertEquals(1L, first.remaining(1299))
        assertEquals(0L, first.remaining(1300))
        assertEquals(0L, first.remaining(999))
        session.finishCheck(berlin, 1300)
        session.expire(first)
        val second = assertIs<QiblaSession.Source.Reading>(session.source)
        session.checkExpiry(1599)
        assertEquals(second, session.source)
        session.checkExpiry(1600)
        assertEquals(QiblaSession.Source.Expired, session.source)
    }

    @Test fun blockedPermissionOffersSettingsAndDoesNotRepeatThePrompt() {
        var opened = false
        var checks = 0
        val locator = object : PlaceLocator {
            override val switches = MutableStateFlow(LocationSwitches(true, LocationSwitches.Gps.Enabled, false))
            override val openPermissionSettings: () -> Unit = { opened = true }
            override suspend fun locate(): LocateResult {
                checks++
                return LocateResult.Failed(LocateProblem.PermissionBlocked)
            }
        }
        runApp(newStore(), ready = "Use my location", startRoutes = parseStartRoute("qibla"), placeLocator = locator) {
            onNodeWithText("Use my location").performScrollTo().performClick()
            assertShown("Location access is blocked")
            assertShown("Choose a city")
            assertMissing("Check location again")
            onNodeWithText("Open app settings").performScrollTo().performClick()
            assertTrue(opened)
            locator.switches.value = locator.switches.value.copy(permissionGranted = true)
            assertShown("Check location again")
            assertEquals(1, checks)
        }
    }

    @Test
    fun travellingUsesTheCheckedPointForBothCompassAndBearingWithoutSavingIt() {
        val home = PrayerPlace("New York", "United States", Coordinates(40.7128, -74.006), "America/New_York")
        val store = newStore()
        runBlocking { store.prayer.save(PrayerSettings(place = home, method = CalculationMethod.MuslimWorldLeague)) }
        val away = Coordinates(52.52, 13.405)
        var requests = 0
        val locator = object : PlaceLocator {
            override suspend fun locate(): LocateResult {
                requests++
                return LocateResult.Found(away, 1500.0)
            }
        }
        val compass = QiblaCompass { point ->
            val heading = when (point) {
                home.coordinates -> 90.0
                away -> 0.0
                else -> error("Unexpected compass reference point: $point")
            }
            flowOf(CompassReading.Heading(heading, 5.0))
        }
        val label = "Saved · New York, United States"
        runApp(store, ready = label, startRoutes = parseStartRoute("qibla"),
            placeLocator = locator, qiblaCompass = compass) {
            assertShown("Turn left 32°")
            assertEquals(0, requests)
            onNodeWithText(label).performScrollTo().performClick()
            assertShown("Travelling?", substring = true)
            onNodeWithText("Use my location").performScrollTo().performClick()
            assertShown("Turn right 137°")
            assertEquals(home.coordinates, runBlocking { store.prayer.load(personalData.prayerPlaces) }.place?.coordinates)
            onNodeWithText("Current location · Checked once").performScrollTo().performClick()
            onNodeWithText("Use saved place").performScrollTo().performClick()
            assertShown(label)
            assertShown("Turn left 32°")
            assertEquals(1, requests)
        }
    }

    @Test fun aFailedStartOffersRetryButMissingHardwareUsesTheDiagram() {
        var attempts = 0
        val locator = FixedPlaceLocator(berlin)
        val compass = QiblaCompass {
            attempts++
            flowOf(if (attempts == 1) CompassReading.Issue.StartFailed else CompassReading.Issue.Unavailable)
        }
        runApp(newStore(), ready = "Use my location", startRoutes = parseStartRoute("qibla"),
            placeLocator = locator, qiblaCompass = compass) {
            onNodeWithText("Use my location").performScrollTo().performClick()
            assertShown("Compass couldn’t start")
            assertShown("137°", substring = true)
            assertMissing("Show calibration")
            assertMissing("The compass resumes when readings settle.")
            onNodeWithText("Retry compass").performScrollTo().performClick()
            assertShown(FIXED_LABEL)
            assertShown(CompassReading.Issue.Unavailable.advice(), substring = true)
            assertMissing("Retry compass")
            assertMissing("Live compass")
            assertEquals(2, attempts)
        }
    }

    @Test fun interruptedHeadingKeepsTheBearingAndOnlyLiveReadingsCanGiveTurns() {
        val state = MutableStateFlow<CompassReading>(CompassReading.Heading(90.0, null))
        val locator = FixedPlaceLocator(berlin)
        runApp(newStore(), ready = "Use my location", startRoutes = parseStartRoute("qibla"),
            placeLocator = locator, qiblaCompass = QiblaCompass { state }) {
            assertMissing("137°")
            assertShown("Choose a city")
            onNodeWithText("Use my location").performScrollTo().performClick()
            assertShown("Turn right about 45°")
            for (issue in CompassReading.Issue.entries) {
                state.value = issue
                assertShown(issue.advice(), substring = true)
                assertShown("Fixed diagram", substring = true)
                assertShown("Southeast", substring = true)
                assertShown("137°", substring = true)
                assertMissing("Turn right about 45°")
                assertMissing("Facing the Qibla")
            }
            state.value = CompassReading.Issue.Interference
            assertShown("Show calibration")
            onNodeWithText("Show calibration").performScrollTo().performClick()
            state.value = CompassReading.Issue.Tilted
            assertShown("Calibrate the compass")
            state.value = CompassReading.Heading(90.0, null)
            assertShown("Turn right about 45°")
            onNodeWithText("View diagram").performScrollTo().performClick()
            assertShown(FIXED_LABEL)
            state.value = CompassReading.Heading(180.0, null)
            assertShown(MAP_GUIDE)
            onNodeWithText("Live compass").performScrollTo().performClick()
            assertShown("Turn left about 45°")
            onNodeWithText("Details").performClick()
            assertShown("One-time location")
        }
    }

    @Test fun onlyASteadyReliableTurnTriggersOneConfirmation() {
        val feedback = RecordingHaptics()
        val state = MutableStateFlow<CompassReading>(CompassReading.Heading(90.0, null))
        val locator = FixedPlaceLocator(berlin)
        runApp(newStore(), ready = "Use my location", startRoutes = parseStartRoute("qibla"),
            placeLocator = locator, qiblaCompass = QiblaCompass { state }, haptic = feedback) {
            onNodeWithText("Use my location").performScrollTo().performClick()
            assertShown("Turn right about 45°")
            state.value = CompassReading.Heading(137.0, null)
            assertShown("Close to the Qibla")
            mainClock.advanceTimeBy(800)
            assertMissing("Facing the Qibla")
            assertTrue(feedback.given.isEmpty())
            state.value = CompassReading.Heading(137.0, 5.0)
            waitForIdle()
            mainClock.advanceTimeBy(800)
            assertShown("Facing the Qibla")
            state.value = CompassReading.Heading(143.0, 5.0)
            waitForIdle()
            state.value = CompassReading.Heading(137.0, 5.0)
            waitForIdle()
            mainClock.advanceTimeBy(800)
            assertEquals(listOf(HapticFeedbackType.Confirm), feedback.given)
        }
    }
}
