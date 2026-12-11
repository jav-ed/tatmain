package com.example.quran.feature.reader.marks

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.SURAH_COUNT
import com.example.quran.core.settings.ReaderMark
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The strips and notes on the real imported structure data: numbers and counts only, no Quran text is read or shown. */
class BoundaryLabelsWithImportedMetadataTest {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )

    private fun stripsOf(mark: ReaderMark) = (1..SURAH_COUNT).sumOf { boundaryLabels(metadata, it, setOf(mark)).size }

    @Test
    fun everyPlaceWhereSomethingBeginsGetsExactlyOneStrip() {
        assertEquals(metadata.pageStarts.toSet().size, stripsOf(ReaderMark.Page))
        assertEquals(metadata.juzStarts.toSet().size, stripsOf(ReaderMark.Juz))
        assertEquals(metadata.hizbQuarterStarts.toSet().size, stripsOf(ReaderMark.Hizb))
        assertEquals(metadata.manzilStarts.toSet().size, stripsOf(ReaderMark.Manzil))
        assertEquals(metadata.rukuStarts.toSet().size, stripsOf(ReaderMark.Ruku))
    }

    @Test
    fun theRukusCountedInASurahAreTheNumberTheMetadataStatesForIt() {
        for (surah in metadata.surahs) {
            val labels = boundaryLabels(metadata, surah.number, setOf(ReaderMark.Ruku)).values.toList()
            assertEquals(surah.rukuCount, labels.size, "surah ${surah.number}")
            assertEquals(surah.rukuCount, labels.last().substringAfter(" of ").toInt(), "surah ${surah.number}")
        }
    }

    @Test
    fun everyProstrationOfTheMetadataIsFoundInItsSurah() {
        assertEquals(metadata.sajdahs.size, (1..SURAH_COUNT).sumOf { sajdahsOf(metadata, it).size })
    }

    @Test
    fun theHizbLabelsCountThirtyJuzOfTwoHizbEachAndFourQuarters() {
        val labels = (1..SURAH_COUNT).flatMap { boundaryLabels(metadata, it, setOf(ReaderMark.Hizb)).values }
        assertEquals(240, labels.size)
        assertEquals(60, labels.count { !it.contains("·") })
        assertEquals("Hizb 60", labels.last { !it.contains("·") })
    }
}
