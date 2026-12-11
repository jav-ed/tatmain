package com.example.quran.feature.surahsheet

import com.example.quran.core.data.TanzilMetadataParser
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** The rows of "Go to a surah", worked out from the real metadata (the place each surah was revealed at). */
class SurahChoicesTest {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )

    @Test
    fun theTwoRowsAreTheNextSurahAndTheNearestLaterOneOfTheOtherPlace() {
        for (surah in 1..113) {
            val (next, other) = surahChoices(metadata, surah)
            assertEquals(surah + 1, next.surah?.number, "after $surah")
            val place = assertNotNull(next.surah).revelationPlace
            val expected = (surah + 1..114).firstOrNull { metadata.surah(it).revelationPlace != place }
            assertEquals(expected, other.surah?.number, "the other place after $surah")
        }
    }

    @Test
    fun aRowWithNothingAheadSaysSoAndTheLastSurahHasOneRow() {
        // 110 is the last surah of Madinah.
        val other = surahChoices(metadata, 110)[1]
        assertNull(other.surah)
        assertEquals("Next from Madinah" to "None after 110", other.title to other.line)

        val last = surahChoices(metadata, 114).single()
        assertNull(last.surah)
        assertEquals("This is the last", last.line)
    }
}
