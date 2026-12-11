package com.example.quran.feature.surahlist.search

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.quran.FlowTest
import kotlin.test.Test

/** The search of the All surahs page as a view of its own: what it offers before anything is typed, and how it is left. */
@OptIn(ExperimentalTestApi::class)
class SearchViewFlowTest : FlowTest() {
    @Test
    fun backClosesTheSearchBeforeItLeavesThePage() = runApp(newStore()) {
        assertMissing("Try typing")
        openSurahSearch()
        assertShown("Try typing")

        onNodeWithContentDescription("Back").performClick()

        waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Try typing").isEmpty() }
        assertShown("Al-Faatiha")
    }

    @Test
    fun anExampleGoesIntoTheFieldAndShowsWhatItMeans() = runApp(newStore()) {
        openSurahSearch()

        onNodeWithText("juz 5").performClick()

        assertShown("Juz 5")
    }
}
