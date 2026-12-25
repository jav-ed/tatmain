package com.example.quran.feature.reader.sheets

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test
import kotlinx.coroutines.runBlocking

/** Back closes the sheet that is open and leaves the reader at the ayah. Found on the phone (2026-12-24): the sheets of the reader stayed out of Back, so it left the page under them. */
@OptIn(ExperimentalTestApi::class)
class SheetBackFlowTest : FlowTest() {
    @Test
    fun backClosesOneSheetAfterTheOtherAndStaysAtTheAyah() {
        val store = newStore()
        runBlocking { store.saveSettings(ReadingSettings(translationId = "en.sahih")) }
        runApp(store, ready = "6. Al-An'aam", startRoutes = parseStartRoute("reader:6:100")) {
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText(NOTICE).isNotEmpty() }
            onNodeWithText(NOTICE).performClick()
            assertShown("A known mistake")
            systemBack()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("A known mistake").isEmpty() }
            assertShown(NOTICE)

            // The comparison is an older sheet of the reader, opened from this one.
            onNodeWithText(NOTICE).performClick()
            onNodeWithText("Read this ayah in other translations").performClick()
            assertShown("Translations of ayah 100")
            systemBack()
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Translations of ayah 100").isEmpty() }
            assertShown(NOTICE)
        }
    }

    private companion object {
        const val NOTICE = "A part is missing here. Why?"
    }
}
