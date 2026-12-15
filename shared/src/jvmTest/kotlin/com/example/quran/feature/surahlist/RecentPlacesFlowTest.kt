package com.example.quran.feature.surahlist

import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.model.AyahRef
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** The history of places on the All surahs page (P7): the places before the one the main menu's card continues from, one tap back, and clearable. Only names and numbers are looked at. */
@OptIn(ExperimentalTestApi::class)
class RecentPlacesFlowTest : FlowTest() {
    private fun storeWithHistory() = newStore().also { store ->
        runBlocking {
            store.savePosition(AyahRef(2, 34))
            store.saveRecentPlaces(listOf(AyahRef(2, 34), AyahRef(18, 10)))
        }
    }

    @Test
    fun theHomeSwipeOffersResumeAndHistoryWithoutADetour() = runApp(storeWithHistory(), startRoutes = parseStartRoute("home"), ready = "All features") {
        onRoot().performTouchInput { swipeRight() }
        assertShown("Continue reading")
        assertShown("Recent")
        onNodeWithText("Continue reading").performClick()
        assertShown("2. Al-Baqara")
        systemBack()
        assertShown("Continue reading")
        systemBack()
        assertDescribed("All features")
    }

    @Test
    fun theQuranPageOffersTheEarlierPlacesAndATapOpensTheReaderThere() {
        runApp(storeWithHistory(), startRoutes = parseStartRoute("list")) {
            // The header opens the same history as search without displacing the list.
            assertMissing("Recent places")
            onNodeWithText("Recent").performClick()
            assertShown("Recent places")
            // Continue reading already offers the current place, so history only needs the others.
            assertShown("Al-Kahf · ayah 10")
            onNodeWithText("Al-Kahf · ayah 10").performClick()
            assertShown("18. Al-Kahf")
        }
    }

    @Test
    fun clearingTheHistoryKeepsTheCardToContinueFrom() {
        val store = storeWithHistory()
        runApp(store, startRoutes = parseStartRoute("list")) {
            openSurahSearch()
            onNodeWithContentDescription("Clear places").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Recent places").isEmpty() }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.recentPlaces.isEmpty() }
            onNodeWithContentDescription("Back").performClick()
            assertMissing("Recent")
            // The position is not part of the history: the card of the main menu still continues from it.
            assertEquals(AyahRef(2, 34), runBlocking { store.load() }.lastPosition)
        }
    }

    @Test
    fun readingASurahPutsItsPlaceFirstInTheHistory() {
        val store = newStore()
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.recentPlaces.isNotEmpty() }
            assertEquals(AyahRef(2, 34), runBlocking { store.load() }.recentPlaces.first())
            onNodeWithContentDescription("Back").performClick()
            assertOnAllSurahs()
            openSurahSearch()
            // Nothing earlier yet, so the history shows nothing.
            assertMissing("Recent places")
        }
    }
}
