package com.example.quran.feature.reader.aids

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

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
}
