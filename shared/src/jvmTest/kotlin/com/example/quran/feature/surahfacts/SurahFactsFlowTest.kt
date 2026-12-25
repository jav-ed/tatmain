package com.example.quran.feature.surahfacts

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test

/** The facts of a surah (S13): opened from the surah header in the reader and by holding a surah of the list. */
@OptIn(ExperimentalTestApi::class)
class SurahFactsFlowTest : FlowTest() {

    @Test
    fun theSurahHeaderInTheReaderOpensTheFactsAndBackReturnsToTheReader() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:1")) {
        onNodeWithText("Facts about this surah ›").performClick()
        assertShown("Mushaf pages")
        assertShown("286")

        onNodeWithContentDescription("Back").performClick()
        assertShown("2. Al-Baqara")
    }
}
