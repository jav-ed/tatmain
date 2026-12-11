package com.example.quran.feature.reader.list

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.testMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The counting between list positions and places in a reader that runs on from one surah into the next (R12), on made-up surahs of 5 ayat. */
class ReaderSectionsTest {
    private val metadata = testMetadata(ayahCount = 5)

    @Test
    fun aSurahIsItsHeaderAndItsAyahsAndTheNextOneFollowsAtOnce() {
        val sections = ReaderSections(metadata, firstSurah = 4, loaded = 2)

        assertEquals(12, sections.itemCount)
        assertEquals(0, sections.headerIndex(4))
        assertEquals(6, sections.headerIndex(5))
        assertEquals(3, sections.indexOf(AyahRef(4, 3)))
        assertEquals(7, sections.indexOf(AyahRef(5, 1)))
        assertEquals(11, sections.indexOf(AyahRef(5, 5)))
    }

    @Test
    fun everyItemIsTheAyahItStandsForAndAHeaderIsTheFirstAyahOfItsSurah() {
        val sections = ReaderSections(metadata, firstSurah = 4, loaded = 2)

        assertEquals(AyahRef(4, 1), sections.refAt(0))
        assertEquals(AyahRef(4, 1), sections.refAt(1))
        assertEquals(AyahRef(4, 5), sections.refAt(5))
        assertEquals(AyahRef(5, 1), sections.refAt(6))
        assertEquals(AyahRef(5, 1), sections.refAt(7))
        assertEquals(AyahRef(5, 5), sections.refAt(11))
        for (index in 0 until sections.itemCount) {
            val ref = sections.refAt(index)
            assertTrue(sections.indexOf(ref)!! == index || index == sections.headerIndex(ref.surah), "item $index")
        }
    }

    @Test
    fun aSurahOutsideTheRunHasNoPlace() {
        val sections = ReaderSections(metadata, firstSurah = 4, loaded = 2)

        assertNull(sections.indexOf(AyahRef(3, 1)))
        assertNull(sections.indexOf(AyahRef(6, 1)))
        assertNull(sections.headerIndex(6))
        assertFailsWith<IllegalArgumentException> { sections.refAt(12) }
    }

    @Test
    fun theRunGrowsOneSurahAtATimeOrToReachASurah() {
        val sections = ReaderSections(metadata, firstSurah = 4, loaded = 1)

        assertEquals(5, sections.withNext().lastSurah)
        assertEquals(4, sections.reaching(3).lastSurah)
        assertEquals(7, sections.reaching(7).lastSurah)
        assertEquals(24, sections.reaching(7).itemCount)
    }

    @Test
    fun theRunStopsAtTheLastSurahOfTheQuran() {
        val sections = ReaderSections(metadata, firstSurah = 113, loaded = 2)

        assertEquals(114, sections.lastSurah)
        assertFalse(sections.hasMore)
        assertTrue(ReaderSections(metadata, firstSurah = 113, loaded = 1).hasMore)
        assertFailsWith<IllegalArgumentException> { ReaderSections(metadata, firstSurah = 113, loaded = 3) }
    }

    /** Benefit 9/10: a prepend changes indexes by a whole surah; key identity must keep the visible/saved ayah unchanged. */
    @Test
    fun prependingKeepsKeysAndReferencesWhileShiftingExistingIndexes() {
        val original = ReaderSections(metadata, firstSurah = 4, loaded = 2)
        val earlier = original.withPrevious()
        assertEquals(3, earlier.firstSurah)
        assertEquals(5, earlier.lastSurah)
        assertEquals(6, earlier.itemCount - original.itemCount)
        assertEquals(9, earlier.indexOf(AyahRef(4, 3)))
        assertEquals(AyahRef(4, 3), earlier.refAtKey("4:3"))
        assertEquals(AyahRef(4, 1), earlier.refAtKey("header:4"))
        assertEquals(AyahRef(4, 3), earlier.refAt(9))
        assertTrue(earlier.hasPrevious)
        assertFalse(ReaderSections(metadata, firstSurah = 1, loaded = 1).hasPrevious)
        assertFailsWith<IllegalArgumentException> { ReaderSections(metadata, firstSurah = 1, loaded = 1).withPrevious() }
    }

    /** Benefit 8/10: a malformed or stale key must fail instead of saving a different ayah after index movement. */
    @Test
    fun visibleKeysMustNameAnExistingItemInTheLoadedWindow() {
        val sections = ReaderSections(metadata, firstSurah = 4, loaded = 1)
        for (key in listOf("header:3", "4:6", "not-an-item", "header:no-number", "5:1", 4)) {
            assertFailsWith<IllegalArgumentException> { sections.refAtKey(key) }
        }
    }
}
