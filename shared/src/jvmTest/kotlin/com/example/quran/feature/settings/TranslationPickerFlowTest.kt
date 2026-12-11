package com.example.quran.feature.settings

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertNull

/** Picking a translation by its language first and then its translator (S1), on the page of all reading choices. */
@OptIn(ExperimentalTestApi::class)
class TranslationPickerFlowTest : FlowTest() {
    @Test
    fun theLanguageIsPickedFirstAndThenTheTranslatorOfThatLanguageIsShown() {
        val store = newStore()
        runApp(store, ready = "How you read", startRoutes = parseStartRoute("settings")) {
            // The default is English with one translator, which is shown under its language.
            assertShown("Translation language")
            assertShown("Translator")
            assertShown("Saheeh International")

            onNodeWithText("German").performClick()
            assertShown("Abu Rida")
            assertMissing("Saheeh International")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationId == "de.aburida" }

            // Tapping the language that is already chosen changes nothing.
            onNodeWithText("German").performClick()
            assertShown("Abu Rida")
        }
    }

    @Test
    fun noneRemovesTheTranslatorChoice() {
        val store = newStore()
        runApp(store, ready = "How you read", startRoutes = parseStartRoute("settings")) {
            onNodeWithText("None").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Translator").isEmpty() }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationId == null }
        }
        assertNull(runBlocking { store.load() }.settings.translationId)
    }
}
