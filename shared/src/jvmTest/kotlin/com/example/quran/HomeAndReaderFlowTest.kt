package com.example.quran

import com.example.quran.feature.surahlist.SURAH_SEARCH_HINT
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.navigation.parseStartRoute
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Recent searches on the home screen (N8) and pinching the reader to change the text size (R6). */
@OptIn(ExperimentalTestApi::class)
class HomeAndReaderFlowTest : FlowTest() {
    private val fieldDescription = SURAH_SEARCH_HINT

    @Test
    fun aJumpIsRememberedAsARecentSearchAndCanBeClearedAgain() {
        val store = newStore()
        runApp(store) {
            searchSurahs("2:34")
            onNodeWithContentDescription(fieldDescription).performImeAction()
            assertShown("2. Al-Baqara")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.recentSearches == listOf("2:34") }

            // Back from the reader the search is as it was, with the typed place, so it is emptied to see the recent searches.
            onNodeWithContentDescription("Back").performClick()
            onNodeWithContentDescription(fieldDescription).performTextClearance()
            assertShown("Recent searches")
            // The chip puts the search back in the field, with its results.
            onNodeWithText("2:34").performClick()
            assertShown("Al-Baqara")
        }
    }

    @Test
    fun clearingTheRecentSearchesEmptiesTheListAndTheFile() {
        val store = newStore()
        runBlocking { store.saveRecentSearches(listOf("baqara 34", "mercy")) }
        runApp(store) {
            // What was searched is inside the search, so it does not stand between the reader and the surahs.
            assertMissing("Recent searches")
            openSurahSearch()
            assertShown("Recent searches")
            assertShown("mercy")

            onNodeWithContentDescription("Clear searches").performClick()

            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { onAllNodesWithText("Recent searches").isEmpty() }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.recentSearches.isEmpty() }
        }
    }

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

    @Test
    fun zoomPreviewsAcrossFramesAndCommitsOnLastLift() {
        val store = newStore()
        runApp(store, ready = "2. Al-Baqara", startRoutes = parseStartRoute("reader:2:34")) {
            val list = onAllNodes(hasScrollAction())[0]
            fun height() = onNodeWithTag("reader-ayah-2:34").fetchSemanticsNode().size.height
            fun saved() = runBlocking { store.load() }.settings
            val original = saved()
            val initial = height()
            list.performTouchInput {
                down(0, Offset(centerX, centerY - 100f))
                down(1, Offset(centerX, centerY + 100f))
            }
            // A batched pinch misses a detector that loses the pointers when the text reflows.
            fun span(radius: Float) {
                list.performTouchInput {
                    updatePointerTo(0, Offset(centerX, centerY - radius))
                    updatePointerTo(1, Offset(centerX, centerY + radius))
                    move()
                }
                waitForIdle()
            }
            span(130f)
            val larger = height()
            assertTrue(larger > initial, "First spread: $initial -> $larger")
            span(150f)
            val bigger = height()
            assertTrue(bigger > larger, "Second spread: $larger -> $bigger")
            span(85f)
            val smaller = height()
            assertTrue(smaller < initial, "Reverse pinch: $initial -> $smaller")
            list.performTouchInput { up(0) }
            waitForIdle()
            assertEquals(original.arabicSize, saved().arabicSize)
            list.performTouchInput { up(1) }
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { saved().arabicSize < original.arabicSize }
            val result = saved()
            assertEquals(original.arabicSize * 0.85f, result.arabicSize, 0.01f)
            assertEquals(original.translationSize * 0.85f, result.translationSize, 0.01f)
            assertEquals(smaller, height())
        }
    }
}
