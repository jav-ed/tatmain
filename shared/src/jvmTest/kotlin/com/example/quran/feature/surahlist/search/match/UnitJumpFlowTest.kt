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

    @Test
    fun aPageThatDoesNotExistSaysNothingWasFound() {
        runApp(newStore()) {
            searchSurahs("p605")

            assertShown("Nothing found. Try a surah number, a place like 2:34, a page like p50 or a juz like j5.")
        }
    }

    @Test
    fun aPageRequestIsShownAsAPageAndIsNotSearchedForInTheTranslation() {
        runApp(newStore()) {
            searchSurahs("page 7")

            assertShown("Page 7")
            assertMissing("ayat in the translation")
        }
    }
}
