package com.example.quran.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Saved places: an ayah or a run inside one surah, how it is written, and how a set of them changes (feature P1). Only numbers, no Quran text. */
class SavedPassageTest {
    private fun run(surah: Int, first: Int, last: Int) = SavedPassage(AyahRef(surah, first), AyahRef(surah, last))
    private fun one(surah: Int, ayah: Int) = SavedPassage(AyahRef(surah, ayah))

    @Test
    fun anAyahIsWrittenAsSurahAndAyahAndARunAsSurahFirstAndLast() {
        assertEquals("2:34", one(2, 34).toString())
        assertEquals("2:5-9", run(2, 5, 9).toString())
    }

    @Test
    fun whatIsWrittenIsReadBack() {
        listOf(one(2, 34), run(2, 5, 9), run(114, 1, 6), one(1, 1)).forEach { assertEquals(it, SavedPassage.parse(it.toString())) }
    }

    @Test
    fun aSingleAyahWrittenAsARunOfOneIsTheSameAyah() {
        assertEquals(one(2, 34), SavedPassage.parse("2:34-34"))
        assertTrue(SavedPassage.parse("2:34-34").isSingleAyah)
    }

    @Test
    fun wordsThatAreNotSavedPlacesStopTheRead() {
        listOf("2-34", "2", "2:", "2:x", "2:5-", "2:5-9-12", ":5", "a:5").forEach { word ->
            assertFailsWith<RuntimeException>(word) { SavedPassage.parse(word) }
        }
    }

    @Test
    fun aRunStaysInOneSurahAndRunsForward() {
        assertFailsWith<IllegalArgumentException> { SavedPassage(AyahRef(2, 5), AyahRef(3, 9)) }
        assertFailsWith<IllegalArgumentException> { SavedPassage(AyahRef(2, 9), AyahRef(2, 5)) }
        assertFailsWith<IllegalArgumentException> { SavedPassage.parse("2:9-5") }
    }

    @Test
    fun aRunHoldsItsFirstAndLastAyahAndNothingOutside() {
        val saved = run(2, 5, 9)
        assertEquals(5, saved.ayahCount)
        listOf(5, 7, 9).forEach { assertTrue(AyahRef(2, it) in saved) }
        listOf(4, 10).forEach { assertFalse(AyahRef(2, it) in saved) }
        assertFalse(AyahRef(3, 7) in saved)
    }

    @Test
    fun savedPlacesAreInReadingOrderAShorterRunFirst() {
        val sorted = setOf(run(3, 1, 4), run(2, 5, 9), one(2, 5), one(1, 7)).sorted()
        assertEquals(listOf(one(1, 7), one(2, 5), run(2, 5, 9), run(3, 1, 4)), sorted)
    }

    @Test
    fun savingARunTakesInTheSavedPlacesThatLieInsideItAndKeepsTheOthers() {
        val before = setOf(one(2, 7), run(2, 8, 9), one(2, 20), run(2, 3, 6), one(3, 7))
        val after = before.withSaved(run(2, 5, 10))
        // 2:7 and 2:8-9 are inside 2:5-10. 2:3-6 only overlaps it and stays, as the reader saved it. Other ayat and surahs stay.
        assertEquals(setOf(run(2, 5, 10), one(2, 20), run(2, 3, 6), one(3, 7)), after)
    }

    @Test
    fun savingWhatIsAlreadySavedChangesNothing() {
        assertEquals(setOf(run(2, 5, 9)), setOf(run(2, 5, 9)).withSaved(run(2, 5, 9)))
        // A single ayah inside a saved run is not taken in by it: the app never offers that save (the ayah is already saved), the set just keeps both.
        assertEquals(setOf(run(2, 5, 9), one(2, 7)), setOf(run(2, 5, 9)).withSaved(one(2, 7)))
    }

    @Test
    fun anAyahIsSavedWhenAnyPlaceHoldsItAndRemovingTakesOutEveryPlaceThatHoldsIt() {
        val saved = setOf(run(2, 5, 9), run(2, 8, 12), one(3, 1))
        assertTrue(saved.containsAyah(AyahRef(2, 9)))
        assertFalse(saved.containsAyah(AyahRef(2, 13)))
        assertEquals(listOf(run(2, 5, 9), run(2, 8, 12)), saved.holding(AyahRef(2, 9)))
        assertEquals(setOf(one(3, 1)), saved.withoutAyah(AyahRef(2, 9)))
        assertEquals(setOf(run(2, 8, 12), one(3, 1)), saved.withoutAyah(AyahRef(2, 6)))
    }
}
