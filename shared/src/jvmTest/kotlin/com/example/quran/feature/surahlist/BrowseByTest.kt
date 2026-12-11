package com.example.quran.feature.surahlist

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.AyahRef
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The browse lists on the real imported structure data: numbers and places only, no Quran text is read or shown. */
class BrowseByTest {
    private val metadata = TanzilMetadataParser.parse(
        File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true),
    )

    private fun order(ref: AyahRef) = ref.surah * 1000 + ref.ayah

    @Test
    fun everyListHasTheNumberOfEntriesOfTheMushaf() {
        assertEquals(114, BrowseBy.Surah.starts(metadata).size)
        assertEquals(30, BrowseBy.Juz.starts(metadata).size)
        assertEquals(604, BrowseBy.Page.starts(metadata).size)
        assertEquals(556, BrowseBy.Ruku.starts(metadata).size)
        assertEquals(240, BrowseBy.Hizb.starts(metadata).size)
        assertEquals(7, BrowseBy.Manzil.starts(metadata).size)
    }

    @Test
    fun everyEntryOpensAtAnAyahThatExistsAndTheListsRunInTheOrderOfTheQuran() {
        for (by in BrowseBy.entries) {
            val starts = by.starts(metadata)
            starts.forEachIndexed { index, start ->
                assertTrue(metadata.contains(start), "${by.label} ${index + 1} begins at ${start.surah}:${start.ayah}, which does not exist")
            }
            starts.zipWithNext().forEachIndexed { index, (a, b) ->
                assertTrue(order(a) < order(b), "${by.label} ${index + 2} does not come after ${by.label} ${index + 1}")
            }
        }
    }

    @Test
    fun theFirstEntryOfEveryListIsTheStartOfTheQuran() {
        for (by in BrowseBy.entries) assertEquals(AyahRef(1, 1), by.starts(metadata).first(), by.label)
    }

    // The ayah that comes right after [ref] in reading order.
    private fun after(ref: AyahRef) = if (ref.ayah < metadata.surah(ref.surah).ayahCount) AyahRef(ref.surah, ref.ayah + 1) else AyahRef(ref.surah + 1, 1)

    @Test
    fun theEntriesOfEveryListTileTheQuranWithNoGapAndNoOverlap() {
        for (by in BrowseBy.entries) {
            val starts = by.starts(metadata)
            starts.indices.forEach { index ->
                val end = by.end(metadata, index)
                assertTrue(order(starts[index]) <= order(end), "${by.title(index)} ends before it begins")
                if (index + 1 < starts.size) assertEquals(starts[index + 1], after(end), "${by.title(index)} does not run into ${by.title(index + 1)}")
            }
            assertEquals(metadata.lastAyah, by.end(metadata, starts.size - 1), "${by.label} does not end with the Quran")
        }
    }

    @Test
    fun aRowSaysWhereTheEntryBeginsAndWhereItEnds() {
        // The first page is inside one surah; the row now uses one compact numeric range.
        assertEquals("1:1 \u2013 1:7", BrowseBy.Page.detail(metadata, 0))
        // A juz crossing into another surah must retain both surah numbers in the range.
        assertEquals("1:1 \u2013 2:141", BrowseBy.Juz.detail(metadata, 0))
    }

    @Test
    fun aHizbQuarterIsNamedByItsHizbAndTheNumberInItsStarIsTheHizb() {
        assertEquals("Hizb 1", BrowseBy.Hizb.title(0))
        assertEquals("Hizb 1 · ¼", BrowseBy.Hizb.title(1))
        assertEquals("Hizb 60 · ¾", BrowseBy.Hizb.title(239))
        assertEquals("1", BrowseBy.Hizb.badge(3))
        assertEquals("2", BrowseBy.Hizb.badge(4))
        assertEquals("30", BrowseBy.Juz.badge(29))
    }
}
