package com.example.quran.feature.prayer.qibla

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.FixedPlaceLocator
import com.example.quran.core.prayer.place.LocateProblem
import com.example.quran.core.prayer.place.LocateResult
import com.example.quran.core.prayer.place.LocationSwitches
import com.example.quran.core.prayer.place.PlaceLocator
import com.example.quran.core.prayer.qibla.CompassReading
import com.example.quran.core.prayer.qibla.QiblaCompass
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
}
