package com.example.quran.feature.settings.reading

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import com.example.quran.testing.AssetFiles
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** Several translations under the Arabic (R7): chosen on the translation page, shown in the reader exactly as imported, in the order chosen. */
@OptIn(ExperimentalTestApi::class)
class MoreTranslationsFlowTest : FlowTest() {
    // The text of 2:34 in one imported translation file. The files are read here, nothing is typed.
    private fun imported(id: String): String =
        AssetFiles.file("Translations/Tanzil/$id.txt").readLines(Charsets.UTF_8).first { it.startsWith("2|34|") }.substringAfter("2|34|")

    @Test
    fun theReaderShowsEveryChosenTranslationUnderItsNameAsImported() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(translationId = "en.sahih", extraTranslationIds = listOf("de.aburida"))) }
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText(imported("en.sahih")).isNotEmpty() && onAllNodesWithText(imported("de.aburida")).isNotEmpty() }
            // With more than one translation each says whose words it is.
            assertShown("English · Saheeh International")
            assertShown("German · Abu Rida")
        }
    }

    @Test
    fun oneTranslationHasNoNameAboveIt() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(translationId = "en.sahih")) }
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText(imported("en.sahih")).isNotEmpty() }
            assertMissing("English · Saheeh International")
        }
    }

    @Test
    fun translationsAreAddedMovedAndRemovedOnTheTranslationPage() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(translationId = "en.sahih")) }
        runApp(store, ready = "How you read", startRoutes = parseStartRoute("settings")) {
            assertShown("Also show under the Arabic")
            onNodeWithText("German · Abu Rida").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.extraTranslationIds == listOf("de.aburida") }
            assertShown("1. English · Saheeh International")
            assertShown("2. German · Abu Rida")

            // The second one moving up takes the first place, so it is the chosen translation now.
            onNodeWithContentDescription("Move German · Abu Rida up").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.translationId == "de.aburida" }
            assertEquals(listOf("en.sahih"), runBlocking { store.load() }.settings.extraTranslationIds)

            onNodeWithContentDescription("Remove English · Saheeh International").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.extraTranslationIds.isEmpty() }
            assertEquals("de.aburida", runBlocking { store.load() }.settings.translationId)
            // Only one is shown again, so the order list is gone.
            assertMissing("Shown under the Arabic, in this order")
        }
    }

    @Test
    fun aSecondTapCanReverseTheMoveWhileTheNamesAreCrossing() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(translationId = "en.sahih", extraTranslationIds = listOf("de.aburida", "ur.jalandhry"))) }
        runApp(store, ready = "How you read", startRoutes = parseStartRoute("settings")) {
            mainClock.autoAdvance = false
            try {
                onNodeWithContentDescription("Move German · Abu Rida up").performClick()
                mainClock.advanceTimeBy(112)
                // Tap the newly available action while the two labels still overlap.
                onNodeWithContentDescription("Move English · Saheeh International up").performClick()
            } finally {
                mainClock.autoAdvance = true
            }
            assertShown("1. English · Saheeh International")
            assertShown("2. German · Abu Rida")
        }
    }

    @Test
    fun nothingCanBeAddedWhileNoTranslationIsChosen() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(translationId = null)) }
        runApp(store, ready = "How you read", startRoutes = parseStartRoute("settings")) {
            assertMissing("Also show under the Arabic")
        }
    }

    @Test
    fun threeTranslationsIsTheMostAndTheOfferToAddGoesAway() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(translationId = "en.sahih", extraTranslationIds = listOf("de.aburida", "ur.jalandhry"))) }
        runApp(store, ready = "How you read", startRoutes = parseStartRoute("settings")) {
            assertMissing("Also show under the Arabic")
            assertShown("Three translations is the most under the Arabic. Remove one to add another.")
        }
    }
}
