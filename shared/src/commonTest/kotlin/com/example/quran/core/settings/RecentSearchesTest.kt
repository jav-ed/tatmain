package com.example.quran.core.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class RecentSearchesTest {
    @Test
    fun theNewestSearchGoesFirst() {
        assertEquals(listOf("baqara 34", "2:255"), listOf("2:255").withSearch("baqara 34"))
    }

    @Test
    fun theSameWordsAreKeptOnceInAnyLetterCaseAndMoveToTheFront() {
        assertEquals(listOf("Mercy", "2:255"), listOf("mercy", "2:255").withSearch("Mercy"))
        assertEquals(listOf("2:255", "mercy"), listOf("mercy", "2:255").withSearch("2:255"))
    }

    @Test
    fun spacesAroundTheWordsAreNotPartOfThem() {
        assertEquals(listOf("mercy"), emptyList<String>().withSearch("  mercy "))
    }

    @Test
    fun aBlankSearchChangesNothing() {
        assertEquals(listOf("mercy"), listOf("mercy").withSearch("   "))
    }

    @Test
    fun onlyTheNewestAreKept() {
        val many = (1..MAX_RECENT_SEARCHES).map { "word$it" }
        val updated = many.withSearch("fresh")
        assertEquals(MAX_RECENT_SEARCHES, updated.size)
        assertEquals("fresh", updated.first())
        assertEquals("word${MAX_RECENT_SEARCHES - 1}", updated.last())
    }
}
