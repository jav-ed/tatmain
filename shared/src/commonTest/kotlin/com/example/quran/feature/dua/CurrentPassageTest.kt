package com.example.quran.feature.dua

import com.example.quran.feature.dua.page.VisibleCard
import com.example.quran.feature.dua.page.currentPassage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Which passage of a long dua the pill names: the last card whose top has reached the head of the list. The tops are measured from the head of the list's content (zero or less once a card has reached
 * it), which is where a jump puts a card.
 */
class CurrentPassageTest {
    private fun cards(vararg tops: Pair<Int, Int>) = tops.map { (number, top) -> VisibleCard(number, top) }

    @Test
    fun noPassageIsCurrentWhileTheHeroIsStillAtTheHead() {
        assertNull(currentPassage(cards(1 to 300, 2 to 900), total = 6, atEnd = false))
    }

    @Test
    fun theLastCardThatHasReachedTheHeadIsTheCurrentOne() {
        assertEquals(3, currentPassage(cards(2 to -900, 3 to -40, 4 to 420), total = 6, atEnd = false))
    }

    @Test
    fun aCardThatSitsExactlyAtTheHeadCounts() {
        // A jump puts the card there, so the pill and the sheet must agree with the jump.
        assertEquals(4, currentPassage(cards(3 to -500, 4 to 0, 5 to 460), total = 6, atEnd = false))
    }

    @Test
    fun aTallCardThatFillsTheScreenStaysCurrent() {
        assertEquals(2, currentPassage(cards(2 to -1500), total = 6, atEnd = false))
    }

    @Test
    fun atTheEndOfTheListItIsTheLastPassageEvenWhenThatCardNeverReachedTheHead() {
        assertEquals(6, currentPassage(cards(5 to -120, 6 to 380), total = 6, atEnd = true))
    }

    @Test
    fun aDuaThatIsWhollyInViewHasNoCurrentPassageEvenAtTheEnd() {
        assertNull(currentPassage(cards(1 to 200, 2 to 500, 3 to 800, 4 to 1100), total = 4, atEnd = true))
    }
}
