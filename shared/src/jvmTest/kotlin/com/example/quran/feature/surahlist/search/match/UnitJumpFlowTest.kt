package com.example.quran.feature.surahlist.search.match

import com.example.quran.feature.surahlist.SURAH_SEARCH_HINT
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performImeAction
import com.example.quran.FlowTest
import kotlinx.coroutines.runBlocking
import kotlin.test.Test

/** The quick jump with a page or a juz by prefix (N1): the row says which one it is, and Enter opens the reader there. */
@OptIn(ExperimentalTestApi::class)
class UnitJumpFlowTest : FlowTest() {
    private val fieldDescription = SURAH_SEARCH_HINT

    @Test
    fun aJuzByPrefixShowsItsRowAndEnterOpensTheReaderThere() {
        val store = newStore()
        runApp(store) {
            searchSurahs("j2")

            // Juz 2 begins inside surah 2, so the row names that surah and the reader opens in it.
            assertShown("Juz 2")
            onNodeWithContentDescription(fieldDescription).performImeAction()

            assertShown("2. Al-Baqara")
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.recentSearches == listOf("j2") }
        }
    }
}
