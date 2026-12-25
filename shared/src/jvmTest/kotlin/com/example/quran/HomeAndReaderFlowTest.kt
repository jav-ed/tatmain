package com.example.quran

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

/** Recent searches on the home screen (N8) and pinching the reader to change the text size (R6). */
@OptIn(ExperimentalTestApi::class)
class HomeAndReaderFlowTest : FlowTest() {

    @Test
    fun spreadingTwoFingersOnTheReaderEnlargesBothTextSizesAndTheChoiceIsSaved() {
        val store = newStore()
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            onAllNodes(hasScrollAction())[0].performTouchInput {
                pinch(
                    start0 = Offset(centerX - 40f, centerY), end0 = Offset(centerX - 200f, centerY),
                    start1 = Offset(centerX + 40f, centerY), end1 = Offset(centerX + 200f, centerY),
                )
            }

            val defaults = ReadingSettings()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.arabicSize > defaults.arabicSize }
            val saved = runBlocking { store.load() }.settings
            assertTrue(saved.translationSize > defaults.translationSize, "the translation grows with the Arabic")
            assertTrue(saved.arabicSize <= 52f && saved.translationSize <= 28f, "both stay inside their ranges")
        }
    }
}
