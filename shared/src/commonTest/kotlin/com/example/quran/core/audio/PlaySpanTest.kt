package com.example.quran.core.audio

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.testMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** A page or a juz as the parts the player plays (feature A8), on made-up structure data where every surah has 20 ayat. */
class PlaySpanTest {
    private fun part(surah: Int, ayahs: IntRange) = SpanPart(surah, ayahs, "Surah $surah", 20)

    // What a span plays: the surah and the ayat of each part.
    private fun shapeOf(span: PlaySpan) = span.parts.map { it.surah to it.ayahs }

    // Page 1 begins at 1:1, page 2 in the middle of surah 1, page 3 at the start of surah 3, page 4 in the last ayah of surah 114.
    private val metadata = testMetadata(
        ayahCount = 20,
        pageStarts = listOf(AyahRef(1, 1), AyahRef(1, 15), AyahRef(3, 1), AyahRef(114, 20)),
        juzStarts = listOf(AyahRef(1, 1), AyahRef(2, 6)),
    )

    @Test
    fun aPageInsideOneSurahIsOnePart() {
        assertEquals(PlaySpan("Page 1", listOf(part(1, 1..14))), metadata.pageSpan(1))
    }

    @Test
    fun aPageThatCrossesSurahsHasAPartForEachSurahItTouches() {
        assertEquals(PlaySpan("Page 2", listOf(part(1, 15..20), part(2, 1..20))), metadata.pageSpan(2))
    }

    @Test
    fun theLastPlaceGoesOnToTheEndOfTheQuran() {
        assertEquals(PlaySpan("Page 4", listOf(part(114, 20..20))), metadata.pageSpan(4))
        assertEquals((2..114).map { it to (if (it == 2) 6 else 1)..20 }, shapeOf(metadata.juzSpan(2)))
    }

    @Test
    fun theSpanOfAnAyahIsTheOneThatHoldsIt() {
        assertEquals("Page 2", metadata.pageSpanOf(AyahRef(2, 7)).title)
        assertEquals("Juz 1", metadata.juzSpanOf(AyahRef(2, 5)).title)
        assertEquals("Juz 2", metadata.juzSpanOf(AyahRef(2, 6)).title)
    }

    @Test
    fun aPartKnowsTheNameAndSizeOfItsSurah() {
        val second = metadata.pageSpan(2).parts[1]
        assertEquals("Surah 2", second.surahName)
        assertEquals(20, second.surahAyahCount)
    }

    @Test
    fun theAyahsOfASpanAreCounted() {
        assertEquals(26, metadata.pageSpan(2).ayahCount)
    }

    @Test
    fun aPlaceThatDoesNotExistIsAnError() {
        assertFailsWith<IllegalArgumentException> { metadata.pageSpan(5) }
        assertFailsWith<IllegalArgumentException> { metadata.juzSpan(0) }
    }

    @Test
    fun partsThatDoNotFollowEachOtherAreAnError() {
        assertFailsWith<IllegalArgumentException> { PlaySpan("Gap", listOf(part(1, 15..20), part(3, 1..20))) }
        assertFailsWith<IllegalArgumentException> { PlaySpan("Mid", listOf(part(1, 15..20), part(2, 3..20))) }
        assertFailsWith<IllegalArgumentException> { PlaySpan("None", emptyList()) }
    }
}
