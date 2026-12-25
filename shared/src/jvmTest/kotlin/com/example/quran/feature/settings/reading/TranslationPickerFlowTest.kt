package com.example.quran.feature.settings.reading

import androidx.compose.ui.test.*
import com.example.quran.FlowTest
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Browsing never changes what is read. An explicit choice updates the shared reading settings. */
@OptIn(ExperimentalTestApi::class)
class TranslationPickerFlowTest : FlowTest() {
    @Test
    fun searchAndBackKeepTheChoiceUntilAnEditionIsPicked() {
        val store = newStore()
        runApp(store, ready = "How you read", startRoutes = parseStartRoute("settings")) {
            assertShown("English · Rowwad Translation Center")
            onNodeWithText("Translation language").performClick()
            onNodeWithContentDescription("Language or translator").performTextInput("abu")
            assertMissing("Urdu")
            onNodeWithText("German").performClick()
            assertShown("Available offline")
            systemBack()
            assertShown("German")
            assertMissing("Urdu")
            assertEquals("en.rwwad", runBlocking { store.load() }.settings.translationId)
            onNodeWithText("German").performClick()
            onNodeWithText("Abu Rida").performClick()
            assertShown("German · Abu Rida")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationId == "de.aburida" }
        }
    }

    @Test
    fun transliterationIsIndependentAndArabicOnlyClearsBoth() {
        val store = newStore()
        runApp(store, ready = "How you read", startRoutes = parseStartRoute("settings"), reducedMotion = true) {
            onNodeWithText("Translation language").performClick()
            onNodeWithText("Transliteration").performClick()
            onNodeWithText("English").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.extraTranslationIds == listOf("en.transliteration") }
            systemBack()
            onNodeWithText("Arabic only").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationId == null }
        }
        assertNull(runBlocking { store.load() }.settings.translationId)
    }
}
