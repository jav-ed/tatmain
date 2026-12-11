package com.example.quran.core.audio

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SURAH_COUNT
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The pages and the juz as spans on the real imported structure data: numbers and counts only, no Quran text is read or shown. */
class PlaySpanWithImportedMetadataTest {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )

    private val everyAyah = (1..SURAH_COUNT).flatMap { surah -> (1..metadata.surah(surah).ayahCount).map { AyahRef(surah, it) } }

    private fun refsOf(spans: List<PlaySpan>) = spans.flatMap { span -> span.parts.flatMap { part -> part.ayahs.map { AyahRef(part.surah, it) } } }

    @Test
    fun theSixHundredAndFourPagesTogetherAreTheWholeQuranOnceInOrder() {
        val pages = (1..metadata.pageStarts.size).map { metadata.pageSpan(it) }
        assertEquals(604, pages.size)
        assertEquals(everyAyah, refsOf(pages))
    }

    @Test
    fun theThirtyJuzTogetherAreTheWholeQuranOnceInOrder() {
        val juz = (1..metadata.juzStarts.size).map { metadata.juzSpan(it) }
        assertEquals(30, juz.size)
        assertEquals(everyAyah, refsOf(juz))
    }

    @Test
    fun everyAyahIsInTheSpanOfItsOwnPageAndJuz() {
        for (ref in everyAyah) {
            val page = metadata.pageSpanOf(ref)
            val juz = metadata.juzSpanOf(ref)
            assertEquals(true, page.parts.any { it.surah == ref.surah && ref.ayah in it.ayahs }, "$ref in ${page.title}")
            assertEquals(true, juz.parts.any { it.surah == ref.surah && ref.ayah in it.ayahs }, "$ref in ${juz.title}")
        }
    }
}
