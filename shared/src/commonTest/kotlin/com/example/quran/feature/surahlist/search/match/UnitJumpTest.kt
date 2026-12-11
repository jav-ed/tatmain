package com.example.quran.feature.surahlist.search.match

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.testMetadata
import com.example.quran.feature.surahlist.BrowseBy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * A page or a juz asked for by prefix, on made-up structure data: surah n has 20 ayat, juz k begins at ayah 5 of
 * surah 3k, and page n begins six pages to a surah, three ayat apart. No Quran text and no real boundaries.
 */
class UnitJumpTest {
    private val metadata = testMetadata(
        juzStarts = (1..30).map { AyahRef(it * 3, 5) },
        pageStarts = (1..604).map { AyahRef((it - 1) / 6 + 1, (it - 1) % 6 * 3 + 1) },
    )

    private fun places(input: String) = findPlaces(input, metadata).map { it.surah.number to it.ayah }

    @Test
    fun aJuzByPrefixOpensWhereItBegins() {
        assertEquals(listOf(15 to 5), places("j5"))
        assertEquals(listOf(3 to 5), places("j1"))
        assertEquals(listOf(90 to 5), places("j30"))
    }

    @Test
    fun aPageByPrefixOpensWhereItBegins() {
        assertEquals(listOf(9 to 4), places("p50"))
        assertEquals(listOf(1 to 1), places("p1"))
        assertEquals(listOf(101 to 10), places("p604"))
    }

    @Test
    fun theWordsPageAndJuzAndASpaceAndCapitalsWorkToo() {
        assertEquals(places("p50"), places("page 50"))
        assertEquals(places("p50"), places("Page50"))
        assertEquals(places("j5"), places("juz 5"))
        assertEquals(places("j5"), places("  J 5 "))
    }

    @Test
    fun theResultSaysWhichPageOrJuzItIs() {
        val target = findPlaces("j5", metadata).single()
        assertEquals(PlaceUnit(BrowseBy.Juz, 5), target.unit)
        assertEquals(PlaceUnit(BrowseBy.Page, 50), findPlaces("p50", metadata).single().unit)
    }

    @Test
    fun aNumberOutsideTheBookFindsNothingAndDoesNotFallBackToNames() {
        assertEquals(emptyList(), places("j0"))
        assertEquals(emptyList(), places("j31"))
        assertEquals(emptyList(), places("p0"))
        assertEquals(emptyList(), places("p605"))
        assertEquals(emptyList(), places("p99999999999999999999"))
    }

    @Test
    fun otherInputStillGoesToTheSurahMatching() {
        assertEquals(listOf(2 to 14), places("2:14"))
        assertEquals(emptyList(), places("p"))
        assertNull(parseUnitRequest("j"))
        assertNull(parseUnitRequest("2:34"))
        assertNull(parseUnitRequest("juz five"))
    }

    @Test
    fun aRequestForAPageIsNoTextSearch() {
        assertEquals(false, isTextQuery("p50"))
        assertEquals(true, isTextQuery("pages"))
    }
}
