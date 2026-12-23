package com.example.quran.feature.reader.actions

import com.example.quran.core.model.RevelationPlace
import com.example.quran.core.model.SurahInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Made-up ASCII stand-ins for the text, so no Quran text is typed here. The real text is checked in the jvmTest. */
class AyahCopyTextTest {
    private val arabicSource = "Tanzil Project, tanzil.net"

    private val surah = SurahInfo(
        number = 7, ayahCount = 12, arabicName = "arabic-name", transliteratedName = "Test-Surah", englishName = "The Test",
        revelationPlace = RevelationPlace.Meccan, revelationOrder = 3, rukuCount = 2,
    )

    @Test
    fun theArabicComesFirstThenThePlaceAndTheCredit() {
        val text = ayahCopyText(surah, 5, "ARABIC LINE ", arabicSource, translation = null, translationCredit = null)
        assertEquals("ARABIC LINE \n\nTest-Surah 7:5\nArabic text: Tanzil Project, tanzil.net", text)
    }

    @Test
    fun aShownTranslationFollowsTheArabicAndGetsItsOwnCredit() {
        val text = ayahCopyText(surah, 5, "ARABIC", arabicSource, translation = " translated, with spaces ", translationCredit = "Some Translation, tanzil.net/trans")
        assertEquals(
            "ARABIC\n translated, with spaces \n\nTest-Surah 7:5\nArabic text: Tanzil Project, tanzil.net\nTranslation: Some Translation, tanzil.net/trans",
            text,
        )
    }

    @Test
    fun aRunGivesEachAyahItsArabicAndItsTranslationAndNamesTheWholeRun() {
        val text = passageCopyText(surah, 5, listOf("ARABIC 5", "ARABIC 6", "ARABIC 7"), arabicSource, listOf("TRANSLATED 5", "TRANSLATED 6", "TRANSLATED 7"), "Some Translation, tanzil.net/trans")
        assertEquals(
            "ARABIC 5\nTRANSLATED 5\n\nARABIC 6\nTRANSLATED 6\n\nARABIC 7\nTRANSLATED 7\n\nTest-Surah 7:5-7\n" +
                "Arabic text: Tanzil Project, tanzil.net\nTranslation: Some Translation, tanzil.net/trans",
            text,
        )
    }

    @Test
    fun aRunWithoutATranslationIsTheArabicAyahsOneAfterTheOther() {
        assertEquals(
            "ARABIC 5\n\nARABIC 6\n\nTest-Surah 7:5-6\nArabic text: Tanzil Project, tanzil.net",
            passageCopyText(surah, 5, listOf("ARABIC 5", "ARABIC 6"), arabicSource, translation = null, translationCredit = null),
        )
    }

    @Test
    fun oneAyahThroughTheRunFunctionIsTheTextOfTheAyahFunction() {
        assertEquals(
            ayahCopyText(surah, 5, "ARABIC", arabicSource, "TRANSLATED", "Some Translation, tanzil.net/trans"),
            passageCopyText(surah, 5, listOf("ARABIC"), arabicSource, listOf("TRANSLATED"), "Some Translation, tanzil.net/trans"),
        )
    }

    @Test
    fun aRunNeedsAnAyahAndAsManyTranslationsAsAyahs() {
        assertFailsWith<IllegalArgumentException> { passageCopyText(surah, 5, emptyList(), arabicSource, null, null) }
        assertFailsWith<IllegalArgumentException> { passageCopyText(surah, 5, listOf("A", "B"), arabicSource, listOf("T"), "Some Translation, tanzil.net/trans") }
    }

    @Test
    fun aTranslationWithoutItsNameStopsTheCopy() {
        assertFailsWith<IllegalArgumentException> { ayahCopyText(surah, 5, "ARABIC", arabicSource, translation = "t", translationCredit = null) }
        assertFailsWith<IllegalArgumentException> { ayahCopyText(surah, 5, "ARABIC", arabicSource, translation = null, translationCredit = "n") }
    }
}
