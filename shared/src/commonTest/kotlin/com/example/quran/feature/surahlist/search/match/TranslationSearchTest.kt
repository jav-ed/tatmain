package com.example.quran.feature.surahlist.search.match

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.text.Passages
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.translation.TranslationInfo
import com.example.quran.core.search.translation.SearchText
import com.example.quran.core.search.translation.TranslationSearch
import com.example.quran.core.search.translation.translationSearchWords
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Made-up ASCII text, so no Quran text or translation is typed here. */
class TranslationSearchTest {
    // Surah 1 has four ayat, surah 2 has two, and every other surah has one.
    private val passages = Passages(
        List(114) { index ->
            when (index + 1) {
                1 -> listOf("The Alpha and the beta", "Beta only", "ALPHA beta gamma", "nothing here")
                2 -> listOf("alpha again", "the end")
                else -> listOf("filler")
            }
        },
    )
    private val source = Translation(TranslationInfo("fixture", "Synthetic source", "Fixture author", "English", "fixture", "fixture:search"), passages)
    private val search = TranslationSearch(load = { source })

    @Test
    fun everyWordMustBeThereAndCaseDoesNotMatter() = runTest {
        val result = search.search(listOf("fixture"), "alpha BETA", limit = 10)
        assertEquals(listOf(AyahRef(1, 1), AyahRef(1, 3)), result.hits.map { it.ref })
        assertEquals(2, result.total)
    }

    @Test
    fun theLimitCutsTheListButNotTheCount() = runTest {
        val result = search.search(listOf("fixture"), "alpha", limit = 2)
        assertEquals(2, result.hits.size)
        assertEquals(3, result.total)
        assertEquals(listOf(AyahRef(1, 1), AyahRef(1, 3)), result.hits.map { it.ref })
    }

    @Test
    fun aHitHoldsTheTextExactlyAsItIs() = runTest {
        assertEquals("ALPHA beta gamma", search.search(listOf("fixture"), "gamma", limit = 5).hits.single().text)
    }

    @Test
    fun onlyInputWithLettersAndEnoughOfThemIsASearch() {
        assertTrue(isTextQuery("abc"))
        assertTrue(isTextQuery("a bc"))
        assertFalse(isTextQuery("a b"))
        assertFalse(isTextQuery("ab"))
        assertFalse(isTextQuery("2:34"))
        assertFalse(isTextQuery("  1 2 "))
    }

    @Test
    fun highlightsMarkEveryWordEvenWhenTheyTouchOrRepeat() {
        assertEquals(listOf(0..4, 10..14), SearchText.from("Alpha and alpha").ranges(translationSearchWords("alpha")))
        // "ab" and "bc" overlap in "abc", so they are one range.
        assertEquals(listOf(0..2), SearchText.from("abc").ranges(translationSearchWords("ab bc")))
        assertEquals(emptyList(), SearchText.from("abc").ranges(translationSearchWords("zzz")))
    }
}
