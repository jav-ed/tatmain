package com.example.quran.feature.prayer

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.quran.FlowTest
import com.example.quran.core.prayer.PolarChoice
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.FixedPlaceLocator
import com.example.quran.core.prayer.place.LocateProblem
import com.example.quran.core.prayer.place.LocateResult
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.prayer.place.WorldPlaces
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.feature.prayer.place.PlaceWords
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The prayer times pages as a reader uses them, with a clock that stands still so the times are the same on every machine: the empty page that asks, the choosing of a
 * place and a method, the day, a day without times, the typed coordinates and the small choices. The numbers of the times themselves are proven in the core tests.
 */
@OptIn(ExperimentalTestApi::class)
class PrayerFlowTest : FlowTest() {
    private fun clockAt(moment: String) = JavaZonedClock(now = { Instant.parse(moment).epochSecond })

    // Friday 9 October 2026 at 12:30 UTC, 15:30 in Makkah: Asr is the prayer that has begun and Maghrib comes at 18:01.
    private val friday = clockAt("2026-10-09T12:30:00Z")
    private val makkah = PrayerSettings(place = runBlocking { WorldPlaces.load() }.search("makkah").single(), method = CalculationMethod.UmmAlQura)

    private fun storeWith(settings: PrayerSettings): SettingsStore = newStore().also { runBlocking { it.prayer.save(settings) } }

    private fun SettingsStore.saved(): PrayerSettings = runBlocking { prayer.load(personalData.prayerPlaces) }

    private fun SkikoComposeUiTest.waitForSaved(store: SettingsStore, what: String, check: (PrayerSettings) -> Boolean) =
        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { check(store.saved()) }.also { assertEquals(true, check(store.saved()), what) }

    private fun SkikoComposeUiTest.typeInto(field: String, text: String) = onNode(hasSetTextAction() and hasContentDescription(field)).performTextInput(text)

    private fun SkikoComposeUiTest.clear(field: String) = onNode(hasSetTextAction() and hasContentDescription(field)).performTextClearance()

    @Test
    fun choosingACityShowsTimesImmediatelyAndTheMethodCanBeChangedInPlace() {
        val store = newStore()
        runApp(store, ready = "Choose your place", startRoutes = parseStartRoute("prayer"), zonedClock = friday) {
            typeInto("Search by city or country", "makkah")
            assertShown("Makkah")
            onNodeWithText("Makkah").performClick()
            assertShown("Makkah, Saudi Arabia")
            assertShown("05:00")
            assertShown("Karachi (default)")
            assertMissing("Asr begins", substring = true)
            waitForSaved(store, "choosing just a city gives a complete timetable") { it.place?.name == "Makkah" && it.method == CalculationMethod.Karachi }

            onNodeWithText("Calculation method").performScrollTo().performClick()
            onNodeWithText("Umm al-Qura University, Makkah").performScrollTo().performClick()
            waitForSaved(store, "the reader's own choice replaces Karachi") { it.method == CalculationMethod.UmmAlQura }
            onNodeWithContentDescription("Back").performClick()
            assertShown("04:58")
            assertMissing("Karachi (default)")
        }
    }

    @Test
    fun aTemporaryQiblaReadingLeavesThePrayerPlaceAlone() {
        val store = storeWith(makkah)
        val locator = FixedPlaceLocator(LocateResult.Found(Coordinates(52.52, 13.405), 1500.0))
        runApp(store, ready = "Use my location", startRoutes = parseStartRoute("qibla"), zonedClock = friday, placeLocator = locator) {
            assertMissing("324°", substring = true)
            onNodeWithText("Use my location").performScrollTo().performClick()
            assertShown("137°", substring = true)
            assertShown("Fixed diagram · North at the top")
            onNodeWithText("Current location · Checked once").performScrollTo().performClick()
            assertEquals("Makkah", store.saved().place?.name)
            onNodeWithText("Use saved place").performScrollTo().performClick()
            assertMissing("137°", substring = true)
        }
    }

    @Test
    fun aDayWithoutTimesSaysWhyAndTheTimesOfThe48thParallelAreOnlyShownWhenAsked() {
        val tromso = PrayerPlace("Tromso", null, Coordinates(69.6492, 18.9553), "Europe/Oslo")
        val store = storeWith(PrayerSettings(place = tromso, method = CalculationMethod.MuslimWorldLeague))
        runApp(store, ready = "No times today at Tromso", startRoutes = parseStartRoute("prayer"), zonedClock = clockAt("2026-06-21T12:00:00Z")) {
            assertShown("Around this day the sun does not rise or set at Tromso", substring = true)
            assertMissing("Maghrib")
            assertEquals(PolarChoice.Message, store.saved().polar)

            onNodeWithText("Use the 48th parallel").performClick()
            waitForSaved(store, "the choice of the 48th parallel is saved") { it.polar == PolarChoice.Parallel48 }
            assertShown("Maghrib")
            // The times say what they are: never the times of Tromso.
            assertShown("These are the times of the 48th parallel at your longitude, as you chose.", substring = true)
        }
    }

    @Test
    fun typedCoordinatesAreCheckedBeforeThePlaceCanBeUsedAndThenItIsSaved() {
        val store = storeWith(PrayerSettings(method = CalculationMethod.UmmAlQura))
        runApp(store, ready = "Search by city or country", startRoutes = parseStartRoute("prayer:place"), zonedClock = friday) {
            assertMissing("Save and use this place")
            onNodeWithText("Enter coordinates").performScrollTo().performClick()
            onNodeWithText("Save and use this place").performScrollTo().assertIsNotEnabled()

            typeInto("Latitude", "95")
            assertShown("Latitude is between -90 and 90 degrees (north is positive).")
            onNodeWithText("Save and use this place").assertIsNotEnabled()

            // A comma is accepted for the point of the decimals, because many keyboards give one.
            clear("Latitude")
            typeInto("Latitude", "21,4225")
            typeInto("Longitude", "39.8262")
            clear("Time zone")
            typeInto("Time zone", "Nowhere/City")
            assertShown("Nowhere/City", substring = true)
            onNodeWithText("Save and use this place").assertIsNotEnabled()

            clear("Time zone")
            typeInto("Time zone", "Asia/Riyadh")
            onNodeWithText("Save and use this place").performScrollTo().assertIsEnabled().performClick()

            waitForSaved(store, "the typed place is saved") { it.place?.zoneId == "Asia/Riyadh" }
            val place = store.saved().place!!
            assertEquals(Coordinates(21.4225, 39.8262), place.coordinates)
            assertNull(place.country)
            assertEquals("21.4225, 39.8262", place.name)
        }
    }

    @Test
    fun removingThePlaceTakesItOutOfTheSavedChoicesAndKeepsTheMethod() {
        val store = storeWith(makkah)
        runApp(store, ready = "Saved places", startRoutes = parseStartRoute("prayer:place"), zonedClock = friday) {
            onNodeWithContentDescription("Delete saved place Makkah, Saudi Arabia").performClick()
            onNodeWithText("Delete").performClick()
            waitForSaved(store, "the place is gone") { it.place == null }
            assertEquals(CalculationMethod.UmmAlQura, store.saved().method)
        }
    }

    @Test
    fun useMyPlaceSavesThePointToAboutAKilometreWithTheZoneOfThePhone() {
        val store = storeWith(PrayerSettings(method = CalculationMethod.UmmAlQura))
        val locator = FixedPlaceLocator(LocateResult.Found(Coordinates(48.13743, 11.57549)))
        runApp(store, ready = "Use my place", startRoutes = parseStartRoute("prayer:place"), zonedClock = friday, placeLocator = locator) {
            onNodeWithText("Use my place").performClick()

            waitForSaved(store, "the place of the phone is saved") { it.place?.name == "My place" }
            assertEquals(CalculationMethod.UmmAlQura, store.saved().method)
            val place = store.saved().place!!
            assertEquals(Coordinates(48.14, 11.58), place.coordinates, "kept to two decimals, not the exact point of the reading")
            assertEquals(friday.deviceZoneId, place.zoneId)
            assertNull(place.country)
        }
    }

    @Test
    fun aReadingThatFailedIsSaidInWordsWithTheWayOnAndNothingIsSaved() {
        for (problem in LocateProblem.entries) {
            val store = storeWith(PrayerSettings(method = CalculationMethod.UmmAlQura))
            runApp(store, ready = "Use my place", startRoutes = parseStartRoute("prayer:place"), zonedClock = friday, placeLocator = FixedPlaceLocator(LocateResult.Failed(problem))) {
                onNodeWithText("Use my place").performClick()
                assertShown(PlaceWords.locateProblem(problem))
                assertNull(store.saved().place, "a failed reading saves no place ($problem)")
            }
        }
    }

    @Test
    fun theListFindsAPlaceByTheEnglishNameOfAlQudsAndShowsOnlyTheOwnersName() {
        val store = storeWith(PrayerSettings(method = CalculationMethod.UmmAlQura))
        runApp(store, ready = "Search by city or country", startRoutes = parseStartRoute("prayer:place"), zonedClock = friday) {
            typeInto("Search by city or country", "jerusalem")
            assertShown("Al-Quds")
            assertMissing("Jerusalem")
            assertMissing("Israel", substring = true)
            onNodeWithText("Al-Quds").performClick()
            waitForSaved(store, "Al-Quds is saved") { it.place?.name == "Al-Quds" && it.place?.country == "Palestine" }
        }
    }
}
