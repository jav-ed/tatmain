package com.example.quran.core.cache

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

// The contract every user of the table relies on: nothing is made before it is asked for, a value is made once, and a number that cannot be in the table stops loudly.
class LazyTableTest {
    @Test
    fun aValueIsMadeOnlyWhenAskedForAndOnlyOnce() {
        val made = mutableListOf<Int>()
        val table = LazyTable(5, 9) { number ->
            made += number
            "n$number"
        }

        assertEquals(emptyList(), made, "nothing is made before it is asked for")
        assertEquals("n7", table[7])
        assertEquals("n7", table[7])
        assertEquals("n5", table[5])
        assertEquals(listOf(7, 5), made, "each number is made once, in the order it was asked for")
    }

    @Test
    fun aNumberOutsideTheRangeStopsWithAMessageThatNamesIt() {
        val table = LazyTable(1, 3) { it }

        val below = assertFailsWith<IllegalArgumentException> { table[0] }
        val above = assertFailsWith<IllegalArgumentException> { table[4] }

        assertTrue("0" in below.message.orEmpty() && "1..3" in below.message.orEmpty(), below.message)
        assertTrue("4" in above.message.orEmpty() && "1..3" in above.message.orEmpty(), above.message)
    }

    @Test
    fun aRangeThatEndsBeforeItBeginsIsRefusedWhenTheTableIsMade() {
        val error = assertFailsWith<IllegalArgumentException> { LazyTable(3, 2) { it } }

        assertTrue("3..2" in error.message.orEmpty(), error.message)
    }
}
