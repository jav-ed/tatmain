package com.example.quran.core.dua

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The two choices of the first page of the duas. The rows are made up (plain titles), and their places are only numbers. */
class DuaLookupTest {
    private fun dua(id: String, title: String) = Dua.FromQuran(id, "essentials", title, listOf(SavedPassage(AyahRef(1, 1), AyahRef(1, 1))), Origin.Provider)

    private val first = dua("one", "Made up First")
    private val second = dua("two", "Another one")
    private val third = dua("three", "Made up Third")
    private val duas = listOf(first, second, third)

    // The same dua all day for everyone, the next one the next day, and the first again after the last: a plain rotation, nothing worked out about the reader.
    @Test
    fun todaysDuaIsTheSameAllDayMovesOnWithTheDayAndStartsAgainAfterTheLast() {
        assertEquals(listOf(first, second, third, first, second), (0L..4L).map { DuaLookup.today(duas, it) })
        assertEquals(DuaLookup.today(duas, 20_000), DuaLookup.today(duas, 20_000))
        assertEquals(third, DuaLookup.today(duas, 20_000)) // 20,000 = 3 * 6,666 + 2
        assertFailsWith<IllegalArgumentException> { DuaLookup.today(emptyList(), 5) }
    }

    // A word of the title is enough, in any case and in any order; every word must be there; the order of the list is kept; a field with no word is the caller's mistake.
    @Test
    fun theFilterOfTitlesNeedsEveryWordInAnyCaseAndKeepsTheOrderOfTheList() {
        assertEquals(listOf(first, third), DuaLookup.byTitle(duas, "MADE"))
        assertEquals(listOf(first), DuaLookup.byTitle(duas, "  up fi "))
        assertEquals(listOf(first), DuaLookup.byTitle(duas, "first made"))
        assertEquals(emptyList(), DuaLookup.byTitle(duas, "made nothing"))
        val error = assertFailsWith<IllegalArgumentException> { DuaLookup.byTitle(duas, "   ") }
        assertTrue("at least one word" in error.message.orEmpty(), "The message \"${error.message}\" does not say what is missing")
    }
}
