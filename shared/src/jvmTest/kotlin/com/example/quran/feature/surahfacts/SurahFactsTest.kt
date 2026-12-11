package com.example.quran.feature.surahfacts

import com.example.quran.core.data.KeyedTextParser
import com.example.quran.core.data.KfgqpcJsonParser
import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.ArabicFold
import com.example.quran.core.model.Quran
import com.example.quran.core.model.SURAH_COUNT
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The surah facts (S13) on the real imported files, read from the assets folder. The words are counted by the rule in
 * Project_Manag/Docs/Decisions/word_Count.md. A failure names surahs and numbers, never a piece of the text.
 */
class SurahFactsTest {
    private val assets = File(System.getProperty("quran.assets.dir"))

    private fun read(path: String) = File(assets, path).readBytes().decodeToString(throwOnInvalidSequence = true)

    private val quran = Quran(
        TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml")),
        TanzilTextParser.parse(read("Text/Tanzil/quran-uthmani.txt")).passages,
        TanzilTextParser.parse(read("Text/Tanzil/quran-simple-clean.txt")).passages.map(ArabicFold::fold),
        KfgqpcJsonParser.parse(read("Text/KFGQPC/HafsNastaleeq_Ver10.json"), TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml"))),
        KeyedTextParser.parse(read("Text/QuranWBW/IP-M-ABA-WA.txt"), TanzilMetadataParser.parse(read("Text/Tanzil/quran-data.xml"))),
    )

    private fun facts(surah: Int) = SurahFacts.of(quran, surah)

    @Test
    fun aSignThatStandsAloneBetweenTwoSpacesIsNotAWord() {
        // Made of code points only: a letter, and the small high sign (U+06DA) that the text puts between words.
        assertEquals(2, countWords("بب ۚ ب"))
        assertEquals(1, countWords("ب"))
        assertEquals(0, countWords("ۚ"))
    }

    @Test
    fun theWholeQuranHasThePublishedNumberOfWordsExceptWhereTheSpacingDiffers() {
        val total = (1..SURAH_COUNT).sumOf { facts(it).wordCount }
        // The Quran.com word list counts 77,429. In four ayat (2:181, 8:6, 13:37 and 37:130) Tanzil's text has a space
        // inside what that list writes as one word, so this count is four higher. Checked on 2026-10-09.
        assertEquals(77_433, total)
    }

    @Test
    fun wellKnownSurahsHaveTheirKnownNumberOfWords() {
        assertEquals(29, facts(1).wordCount, "Al-Faatiha, with its Bismillah as the first ayah")
        assertEquals(14, facts(103).wordCount, "Al-Asr")
        assertEquals(10, facts(108).wordCount, "Al-Kawthar")
        assertEquals(15, facts(112).wordCount, "Al-Ikhlaas")
    }

    @Test
    fun theBismillahInFrontOfTheFirstAyahIsTheSameFourWordsEverywhere() {
        fun letters(word: String) = word.filter(Char::isLetter)
        val bismillah = quran.arabic.ayah(AyahRef(1, 1)).split(' ').map(::letters)
        assertEquals(BISMILLAH_WORDS, bismillah.size)
        val different = (2..SURAH_COUNT).filter { it != 9 }.filter { surah ->
            quran.arabic.ayah(AyahRef(surah, 1)).split(' ').take(BISMILLAH_WORDS).map(::letters) != bismillah
        }
        assertEquals(emptyList(), different, "surahs whose first ayah does not begin with the four words of the Bismillah")
    }

    @Test
    fun theJuzAndTheMushafPagesOfWellKnownSurahsAreRight() {
        assertEquals(listOf(1, 1, 1, 1), facts(1).let { listOf(it.firstJuz, it.lastJuz, it.firstPage, it.lastPage) })
        assertEquals(listOf(1, 3, 2, 49), facts(2).let { listOf(it.firstJuz, it.lastJuz, it.firstPage, it.lastPage) })
        assertEquals(listOf(30, 30, 604, 604), facts(114).let { listOf(it.firstJuz, it.lastJuz, it.firstPage, it.lastPage) })
    }

    @Test
    fun everySurahLiesInOrderInTheJuzAndPagesAndTheyEndAtThirtyAnd604() {
        var previousJuz = 1
        var previousPage = 1
        for (surah in 1..SURAH_COUNT) {
            val facts = facts(surah)
            assertTrue(facts.firstJuz <= facts.lastJuz && facts.firstPage <= facts.lastPage, "surah $surah")
            assertTrue(facts.firstJuz >= previousJuz && facts.firstPage >= previousPage, "surah $surah goes backwards")
            previousJuz = facts.lastJuz
            previousPage = facts.lastPage
        }
        assertEquals(30, previousJuz)
        assertEquals(604, previousPage)
    }

    @Test
    fun theProstrationsAreTheOnesTheMetadataStatesAndAllOfThemBelongToASurah() {
        val all = (1..SURAH_COUNT).flatMap { facts(it).prostrations }
        assertEquals(quran.metadata.sajdahs.size, all.size)
        assertEquals(emptyList(), facts(1).prostrations)
        assertEquals(listOf(15), facts(32).prostrations.map { it.start.ayah })
    }
}
