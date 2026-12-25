package com.example.quran.feature.reader.aids

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.example.quran.FlowTest
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/** The focus mode (R13, on by default): the capsules at the top go away while the reader reads forward and come back when they scroll back. */
@OptIn(ExperimentalTestApi::class)
class FocusModeFlowTest : FlowTest() {
    @Test
    fun theTopBarGoesAwayWhenReadingForwardAndComesBackWhenScrollingBack() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(focusMode = true)) }
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            // The bar is there where the reader opened.
            assertDescribed("Listen to this surah")

            onNode(hasScrollAction()).performTouchInput { swipeUp() }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Listen to this surah").isEmpty() }

            onNode(hasScrollAction()).performTouchInput { swipeDown() }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithContentDescription("Listen to this surah").isNotEmpty() }
        }
    }
}
