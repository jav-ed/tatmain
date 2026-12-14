package com.example.quran.feature.prayer.times

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.place.PrayerPlace
import com.example.quran.core.settings.SettingsStore
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The Ramadan card of the prayer page as a reader meets it, on a phone whose clock stands still: on the 12th day of Ramadan 1447 (1 March 2026, 13:00 in Makkah) the card says it, with the
 * time to iftar and the days of the month; on a day outside Ramadan the page has no such card; and the choice of Imsak is saved and shows on the card.
 */
@OptIn(ExperimentalTestApi::class)
class RamadanFlowTest : FlowTest() {
    private fun clockAt(moment: String) = JavaZonedClock(now = { Instant.parse(moment).epochSecond })

    private val makkah = PrayerSettings(place = PrayerPlace("Makkah", "Saudi Arabia", Coordinates(21.4225, 39.8262), "Asia/Riyadh"), method = CalculationMethod.UmmAlQura)

    private fun storeWith(settings: PrayerSettings): SettingsStore = newStore().also { runBlocking { it.prayer.save(settings) } }

    @Test
    fun onADayOfRamadanTheCardSaysTheDayAndTheTimeToIftar() = runApp(storeWith(makkah), ready = "Ramadan 1447 · day 12", startRoutes = parseStartRoute("prayer"), zonedClock = clockAt("2026-03-01T10:00:00Z")) {
        assertShown("Iftar in 5 h 25 min")
        assertShown("At 18:25, with Maghrib.")
        assertShown("The fast begins")
        assertShown("Iftar")
    }

    @Test
    fun afterIftarTheCardSaysTheFastOfTheDayIsOver() = runApp(storeWith(makkah), ready = "Ramadan 1447 · day 12", startRoutes = parseStartRoute("prayer"), zonedClock = clockAt("2026-03-01T17:00:00Z")) {
        assertShown("The fast of today is over")
        assertShown("Iftar was at 18:25. May Allah accept your fast.")
    }

    @Test
    fun outsideRamadanThereIsNoCard() = runApp(storeWith(makkah), ready = "Maghrib", startRoutes = parseStartRoute("prayer"), zonedClock = clockAt("2026-10-12T10:00:00Z")) {
        assertMissing("Ramadan", substring = true)
        assertMissing("Iftar", substring = true)
    }

    @Test
    fun theChoiceOfImsakIsSavedAndTheCardShowsIt() {
        val store = storeWith(makkah)
        runApp(store, ready = "Imsak in Ramadan", startRoutes = parseStartRoute("prayer:settings"), zonedClock = clockAt("2026-03-01T10:00:00Z")) {
            assertEquals(0, runBlocking { store.prayer.load(personalData.prayerPlaces) }.imsakMinutes)
            onNodeWithText("Imsak in Ramadan").performScrollTo().performClick()
            assertShown("10 min")
            onNodeWithText("10 min").performScrollTo().performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.prayer.load(personalData.prayerPlaces) }.imsakMinutes == 10 }
            assertEquals(10, runBlocking { store.prayer.load(personalData.prayerPlaces) }.imsakMinutes)
        }
        runApp(store, ready = "Ramadan 1447 · day 12", startRoutes = parseStartRoute("prayer"), zonedClock = clockAt("2026-03-01T10:00:00Z")) {
            assertShown("Imsak")
            assertShown("05:15")
        }
    }
}
