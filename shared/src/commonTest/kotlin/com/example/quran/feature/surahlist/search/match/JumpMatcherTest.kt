package com.example.quran.feature.surahlist.search.match

import com.example.quran.core.model.RevelationPlace
import com.example.quran.core.model.SurahInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The quick jump on made-up surahs (plain ASCII names and counts), so the tests hold no Quran text and no
 * real names. The same behaviour on the imported metadata is checked in the JVM tests.
 */
class JumpMatcherTest {
    private fun surah(number: Int, transliterated: String, english: String, ayahCount: Int = 50) = SurahInfo(
        number = number,
        ayahCount = ayahCount,
        arabicName = "",
        transliteratedName = transliterated,
        englishName = english,
        revelationPlace = RevelationPlace.Meccan,
        revelationOrder = number,
        rukuCount = 1,
    )

    private val surahs = listOf(
        surah(1, "Al-Alpha", "The Beginning", ayahCount = 7),
        surah(2, "Al-Bravo", "The Garden", ayahCount = 286),
        surah(3, "Ash-Charli'a", "The Rivers"),
        surah(10, "Delta", "The Hill"),
        surah(11, "Echo", "The Wall"),
        surah(100, "Foxtrot", "The Fox"),
    )

    private fun places(input: String) = findJumpTargets(input, surahs).map { it.surah.number to it.ayah }

    @Test
    fun numberAndAyahAreAcceptedWithAnySeparator() {
        assertEquals(false, findJumpTargets("bravo", surahs).single().ayahSpecified)
        assertEquals(true, findJumpTargets("bravo 1", surahs).single().ayahSpecified)
        assertEquals(listOf(2 to 34), places("2 34"))
        assertEquals(listOf(2 to 34), places("2:34"))
        assertEquals(listOf(2 to 34), places("2.34"))
        assertEquals(listOf(2 to 34), places("  2 : 34 "))
    }

    @Test
    fun aSurahNumberAloneOpensTheStartAndListsLongerNumbersAfterIt() {
        assertEquals(listOf(1 to 1, 10 to 1, 11 to 1, 100 to 1), places("1"))
        assertEquals(listOf(100 to 1), places("100"))
    }

    @Test
    fun anAyahPastTheEndOfTheSurahIsNotOffered() {
        assertEquals(emptyList(), places("1 8"))
        assertEquals(listOf(1 to 7), places("1 7"))
        assertEquals(emptyList(), places("2 0"))
    }

    @Test
    fun unknownSurahNumbersFindNothing() {
        assertEquals(emptyList(), places("5"))
        assertEquals(emptyList(), places("115"))
    }

    @Test
    fun nameWorksWithAndWithoutTheArticleAndTheSeparators() {
        assertEquals(listOf(2 to 1), places("bravo"))
        assertEquals(listOf(2 to 1), places("al-bravo"))
        assertEquals(listOf(2 to 1), places("al bravo"))
        assertEquals(listOf(2 to 34), places("bravo 34"))
        assertEquals(listOf(2 to 34), places("Bravo:34"))
    }

    @Test
    fun namesWithApostrophesAndHyphensAreFoundFromAnyWord() {
        assertEquals(listOf(3 to 1), places("charlia"))
        assertEquals(listOf(3 to 1), places("ash-charli'a"))
        assertEquals(listOf(3 to 1), places("ashcharlia"))
    }

    @Test
    fun theEnglishNameWorksToo() {
        assertEquals(listOf(2 to 1), places("garden"))
        assertEquals(listOf(11 to 1), places("the wall"))
    }

    @Test
    fun aPrefixFindsSeveralAndAnExactNameComesFirst() {
        // "a" starts Al-Alpha, and after the article also Alpha, so surah 1 is found once, not twice.
        assertEquals(listOf(1 to 1), places("alp"))
        assertEquals(listOf(11 to 1), places("echo"))
        // Exact beats prefix: Echo is exact for "echo", and there is no other name that starts with it.
        assertEquals(listOf(10 to 1), places("delta"))
    }

    @Test
    fun aTypedWordThatRunsPastTheNameStillFindsIt() {
        assertEquals(listOf(2 to 1), places("bravoh"))
    }

    @Test
    fun emptyAndUnmatchedInputFindNothing() {
        assertEquals(emptyList(), places(""))
        assertEquals(emptyList(), places("   "))
        assertEquals(emptyList(), places(":"))
        assertTrue(places("zzz").isEmpty())
    }
}
