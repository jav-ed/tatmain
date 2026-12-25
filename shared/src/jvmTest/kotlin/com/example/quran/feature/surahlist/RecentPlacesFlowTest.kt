package com.example.quran.feature.surahlist

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.model.AyahRef
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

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
}
