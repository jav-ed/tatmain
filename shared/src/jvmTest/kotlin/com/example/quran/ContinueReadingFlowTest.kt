package com.example.quran

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.core.model.AyahRef
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/** Resume opens the saved position from the menu and the list. Search keeps its own results. */
@OptIn(ExperimentalTestApi::class)
class ContinueReadingFlowTest : FlowTest() {

    @Test
    fun comingBackFromTheReaderTheCardNamesTheAyahTheReaderReached() {
        val store = newStore()
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            // The place is saved once the list has stood still for a moment, and the card follows it.
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.lastPosition == AyahRef(2, 34) }

            // Back to the All surahs page, and from it to the main menu.
            onNodeWithContentDescription("Back").performClick()
            backToMainMenu()

            assertShown("Continue reading")
            assertShown("Ayah 34 of 286")
            onNodeWithText("Continue reading").performClick()
            assertShown("2. Al-Baqara")
        }
    }
}
