package com.example.quran.feature.surahlist.search.match

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.AyahRef
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The quick jump on the real imported surah metadata: numbers and names only, no Quran text is read or shown. */
class JumpWithImportedMetadataTest {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )
    private val surahs = metadata.surahs

    private fun places(input: String) = findJumpTargets(input, surahs).map { it.surah.number to it.ayah }

    @Test
    fun theOwnersExampleOpensSurahTwoAyahThirtyFour() {
        assertEquals(listOf(2 to 34), places("2 34"))
        assertEquals(listOf(2 to 34), places("2:34"))
        assertEquals(listOf(2 to 34), places("baqara 34"))
    }

    @Test
    fun everySurahIsFoundByItsOwnNumberAndByItsOwnTransliteratedName() {
        for (surah in surahs) {
            assertEquals(surah.number to 1, places(surah.number.toString()).first(), "number ${surah.number}")
            assertTrue(
                places(surah.transliteratedName).any { it.first == surah.number },
                "surah ${surah.number} is not found by its own name",
            )
        }
    }

    @Test
    fun theLastAyahOfEverySurahCanBeJumpedToAndThePlaceAfterItCannot() {
        for (surah in surahs) {
            assertEquals(listOf(surah.number to surah.ayahCount), places("${surah.number}:${surah.ayahCount}"))
            assertEquals(emptyList(), places("${surah.number}:${surah.ayahCount + 1}"))
        }
    }

    @Test
    fun everyPageAndEveryJuzIsFoundByItsPrefixAtWhereItBegins() {
        for ((index, start) in metadata.pageStarts.withIndex()) {
            val target = findPlaces("p${index + 1}", metadata).single()
            assertEquals(start, AyahRef(target.surah.number, target.ayah), "page ${index + 1}")
        }
        for ((index, start) in metadata.juzStarts.withIndex()) {
            val target = findPlaces("j${index + 1}", metadata).single()
            assertEquals(start, AyahRef(target.surah.number, target.ayah), "juz ${index + 1}")
        }
        assertEquals(emptyList(), findPlaces("p${metadata.pageStarts.size + 1}", metadata))
        assertEquals(emptyList(), findPlaces("j${metadata.juzStarts.size + 1}", metadata))
    }
}
