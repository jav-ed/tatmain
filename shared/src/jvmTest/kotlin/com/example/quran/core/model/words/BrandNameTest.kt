package com.example.quran.core.model.words

import com.example.quran.core.data.TanzilTextParser
import com.example.quran.core.model.SURAH_COUNT
import com.example.quran.core.model.text.Passages
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The Arabic word of the app's name is the imported file's own word. It is compared with the file, never typed. */
class BrandNameTest {
    private val assets = File(System.getProperty("quran.assets.dir"))

    private fun read(path: String) = File(assets, path).readBytes().decodeToString(throwOnInvalidSequence = true)

    @Test
    fun theWordIsTheEleventhWordOfTheAyahAsTheFileHasIt() {
        val content = read("Text/Tanzil/quran-uthmani.txt")
        val line = content.split('\n').first { it.startsWith("13|28|") }
        val expected = line.substringAfter("13|28|").split(' ')[10]

        assertEquals(expected, BrandName.arabic(TanzilTextParser.parse(content).passages))
    }

    @Test
    fun theWordKeepsItsVowelsAndItsEndingAndCarriesTheRoot() {
        val word = BrandName.arabic(TanzilTextParser.parse(read("Text/Tanzil/quran-uthmani.txt")).passages)
        assertTrue(listOf('ط', 'م', 'ن').all { it in word }, "the three letters of the root")
        // The word is shown with the vowel marks and the case ending of the ayah, nothing taken off.
        assertTrue(word.last() == 'ُ', "the ending is the one of the ayah")
        assertTrue(word.any { it in 'ً'..'ْ' }, "the vowel marks are there")
    }

    @Test
    fun anotherWordAtThatPlaceStopsTheAppInsteadOfBeingShown() {
        val surahs = List(SURAH_COUNT) { surah -> List(if (surah + 1 == 13) 43 else 1) { "a b c d e f g h i j k l" } }
        assertFailsWith<IllegalStateException> { BrandName.arabic(Passages(surahs)) }
    }

    @Test
    fun theLatinNameIsTatmain() {
        assertEquals("Tatmain", BrandName.LATIN)
    }
}
