package com.example.quran.feature.reader.aids

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.quran.FlowTest
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The reading aid that keeps the screen on (R13): only while the reader is open and the reader chose it, and let go of as soon as the reader is left. */
@OptIn(ExperimentalTestApi::class)
class KeepScreenOnFlowTest : FlowTest() {
    @Test
    fun theScreenStaysOnWhileTheReaderIsOpenAndIsLetGoWhenItIsLeft() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(keepScreenOn = true)) }
        val told = mutableListOf<Boolean>()
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), keepScreenOn = { told += it }) {
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { told.lastOrNull() == true }
            onNodeWithContentDescription("Back").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { told.lastOrNull() == false }
        }
    }

    @Test
    fun withoutTheChoiceTheScreenIsNeverKeptOn() {
        val told = mutableListOf<Boolean>()
        runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34"), keepScreenOn = { told += it }) {
            assertShown("2. Al-Baqara")
        }
        assertTrue(told.none { it }, "the screen was kept on without the reader asking for it")
    }

    @Test
    fun theChoiceIsMadeInTheReadingAidsPageOfTheSettingsAndSaved() {
        val store = newStore()
        runApp(store, startRoutes = parseStartRoute("settings:topics")) {
            // The focus mode is on from the start, the screen is not kept on.
            assertShown("Focus mode")
            onNodeWithText("Reading aids").performScrollTo().performClick()
            // A switch row for keeping the screen on, one for the focus mode.
            onNodeWithText("Keep the screen on while reading").performClick()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.settings.keepScreenOn }
        }
        assertEquals(true, runBlocking { store.load() }.settings.keepScreenOn)
    }
}
