package com.example.quran.feature.menu

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.model.AyahRef
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.place.WorldPlaces
import com.example.quran.core.time.JavaZonedClock
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.time.Instant

/**
 * The page of all features, the old main menu, as a reader meets it behind the home (Project_Manag/Docs/Design/Home/linker_Home.md): the Quran's block and every feature are one tap away,
 * the gear opens the settings, and the lines say what each feature has to say, with a clock that stands still so the times are the same on every machine.
 */
@OptIn(ExperimentalTestApi::class)
class MainMenuFlowTest : FlowTest() {
    // Friday 9 October 2026 at 12:30 UTC, 15:30 in Makkah: Maghrib comes at 18:01, in 2 h 31 min. It is 28 Rabi' al-Thani 1448 by Umm al-Qura.
    private val friday = JavaZonedClock(now = { Instant.parse("2026-10-09T12:30:00Z").epochSeconds })

    @Test
    fun aReaderWhoHasNotReadYetIsOfferedTheStartOfTheQuran() = runApp(newStore(), ready = "Overview", startRoutes = parseStartRoute("menu")) {
        assertShown("Start reading")
        assertShown("Al-Faatiha")
    }

    @Test
    fun theCardTakesAReaderBackToWhereTheyStopped() {
        val store = newStore()
        runBlocking { store.savePosition(AyahRef(18, 10)) }
        runApp(store, ready = "Overview", startRoutes = parseStartRoute("menu")) {
            assertShown("Continue reading")
            assertShown("Ayah 10 of 110")
            onNodeWithText("Continue reading").performClick()
            assertShown("18. Al-Kahf")
        }
    }

    @Test
    fun withAPlaceChosenThePrayerLineSaysTheNextPrayerAndItsTime() {
        val store = newStore()
        val makkah = PrayerSettings(place = runBlocking { WorldPlaces.load() }.search("makkah").single(), method = CalculationMethod.UmmAlQura)
        runBlocking { store.prayer.save(makkah) }
        runApp(store, ready = "Overview", startRoutes = parseStartRoute("menu"), zonedClock = friday) {
            assertShown("Maghrib in 2 h 31 min")
            assertShown("18:01")
            onNodeWithText("Prayer times").performClick()
            assertShown("Maghrib")
        }
    }

    @Test
    fun theLinesOfYoursOpenTheirPages() = runApp(newStore(), ready = "Overview", startRoutes = parseStartRoute("menu")) {
        onNodeWithText("Reading goal").performScrollTo().performClick()
        assertShown("Duration")
    }
}
