package com.example.quran.feature.surahfacts

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.quran.FlowTest
import com.example.quran.navigation.parseStartRoute
import kotlin.test.Test

/** The facts of a surah (S13): opened from the surah header in the reader and by holding a surah of the list. */
@OptIn(ExperimentalTestApi::class)
class SurahFactsFlowTest : FlowTest() {
    @Test
    fun theFactsPageShowsEveryLineForTheSurah() = runApp(newStore(), ready = "Mushaf pages", startRoutes = parseStartRoute("facts:2")) {
        for (label in listOf("Revealed in", "Order of revelation", "Ayat", "Words", "Rukus", "Juz", "Mushaf pages", "Prostration")) assertShown(label)
        assertShown("Madinah")
        assertShown("286")
        assertShown("1 to 3")
        assertShown("2 to 49")
        assertShown("Al-Baqara")
    }

    @Test
    fun theSurahHeaderInTheReaderOpensTheFactsAndBackReturnsToTheReader() = runApp(newStore(), ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:1")) {
        onNodeWithText("Facts about this surah ›").performClick()
        assertShown("Mushaf pages")
        assertShown("286")

        onNodeWithContentDescription("Back").performClick()
        assertShown("2. Al-Baqara")
    }

    @Test
    fun holdingASurahOfTheListOpensItsFacts() = runApp(newStore(), startRoutes = parseStartRoute("list")) {
        assertShown("Al-Baqara")
        onAllNodes(hasText("Al-Baqara"))[0].performTouchInput { longClick() }
        // Holding a surah offers what can be done with it; its facts are the third line, after Open and Play.
        assertShown("Open")
        assertShown("Play")
        onNodeWithText("Facts").performClick()

        assertShown("Mushaf pages")
        assertShown("286")
    }
}
