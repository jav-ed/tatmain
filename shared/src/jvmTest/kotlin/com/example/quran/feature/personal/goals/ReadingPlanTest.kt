package com.example.quran.feature.personal.goals

import com.example.quran.core.data.TanzilMetadataParser
import com.example.quran.core.model.AyahNumbering
import com.example.quran.core.model.AyahRef
import com.example.quran.core.personal.ReadingGoal
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** The reading plan on the real surah lengths: where the next portion is, how far the reader is and when the plan ends at this pace. Numbers and places only, no Quran text. */
class ReadingPlanTest {
    private val numbering = AyahNumbering(
        TanzilMetadataParser.parse(File(System.getProperty("quran.assets.dir"), "Text/Tanzil/quran-data.xml").readBytes().decodeToString(throwOnInvalidSequence = true)),
    )
    private val today = 20_000L

    private fun plan(perDay: Int, startIndex: Int = 0, days: Map<Long, Int> = emptyMap()) = ReadingPlan(ReadingGoal(perDay, startIndex, startedOn = today - 3), days, numbering, today)

    @Test
    fun aFreshPlanStartsAtTheFirstAyahAndOffersOnePortion() {
        val plan = plan(perDay = 208)
        assertEquals(0, plan.doneAyahs)
        assertEquals(0, plan.percent)
        assertEquals(Portion(AyahRef(1, 1), AyahRef(2, 201), 208), plan.next)
    }

    @Test
    fun theMarkedDaysMoveThePlanForward() {
        val plan = plan(perDay = 100, days = mapOf(today - 2 to 100, today - 1 to 60))
        assertEquals(160, plan.doneAyahs)
        assertEquals(2, plan.percent)
        // Ayah number 160 is the next to read, and the portion is 100 ayat from it.
        assertEquals(numbering.refAt(160), plan.next?.first)
        assertEquals(numbering.refAt(259), plan.next?.last)
        assertEquals(100, plan.next?.count)
    }

    @Test
    fun aPlanThatBeganInTheMiddleCarriesOnPastTheEndAndBackToTheStart() {
        // It began four ayat before the end of the Quran, so the first portion of ten ayat crosses the end.
        val plan = plan(perDay = 10, startIndex = 6232)
        assertEquals(Portion(AyahRef(114, 3), numbering.refAt(5), 10), plan.next)
        assertEquals(AyahRef(1, 6), plan.next?.last)
    }

    @Test
    fun todayIsDoneOnceAFullPortionIsMarkedAndAnotherCanStillBeRead() {
        val before = plan(perDay = 50, days = mapOf(today to 20))
        assertEquals(false, before.todayDone)
        assertEquals(20, before.doneToday)
        val after = plan(perDay = 50, days = mapOf(today to 50))
        assertEquals(true, after.todayDone)
        assertEquals(numbering.refAt(50), after.next?.first)
    }

    @Test
    fun withAPartOfTodayMarkedTheRestOfTheDaysPortionIsOffered() {
        val plan = plan(perDay = 50, days = mapOf(today - 1 to 50, today to 20))
        assertEquals(70, plan.doneAyahs)
        assertEquals(30, plan.next?.count)
        assertEquals(numbering.refAt(70), plan.next?.first)
        assertEquals(numbering.refAt(99), plan.next?.last)
    }

    @Test
    fun theLastPortionIsOnlyAsLongAsWhatIsLeftAndThePlanThenFinishes() {
        val almost = plan(perDay = 208, days = mapOf(today - 1 to 6236 - 50))
        assertEquals(50, almost.remaining)
        assertEquals(50, almost.next?.count)
        assertEquals(AyahRef(114, 6), almost.next?.last)

        val done = plan(perDay = 208, days = mapOf(today - 1 to 6236 - 50, today to 50))
        assertEquals(true, done.finished)
        assertEquals(100, done.percent)
        assertNull(done.next)
        assertNull(done.finishDay)
    }

    @Test
    fun marksBeyondTheQuranAreCountedAsTheWholeOfIt() {
        assertEquals(6236, plan(perDay = 208, days = mapOf(today to 9_000)).doneAyahs)
    }

    @Test
    fun thePlanEndsOnTheDayOfTheLastPortionAtThePaceOfTheGoal() {
        // Nothing marked yet and 100 a day: 63 days, today is the first of them, so the 63rd is today plus 62.
        assertEquals(today + 62, plan(perDay = 100).finishDay)
        // Today's portion marked: the 62 days that are left start tomorrow.
        assertEquals(today + 62, plan(perDay = 100, days = mapOf(today to 100)).finishDay)
        // Half of today's portion marked: the other half is still today's.
        assertEquals(today + 62, plan(perDay = 100, days = mapOf(today to 50)).finishDay)
        // A day missed costs only that day, there is no penalty and no deadline.
        assertEquals(today + 62, plan(perDay = 100, days = emptyMap()).finishDay)
    }

    @Test
    fun aGoalThatStartsOutsideTheQuranIsAMistake() {
        assertFailsWith<IllegalArgumentException> { plan(perDay = 10, startIndex = 6236) }
    }

    @Test
    fun theAyahsAADayForAGivenNumberOfDaysRoundUp() {
        assertEquals(208, ayahsPerDayToFinishIn(30, 6236))
        assertEquals(104, ayahsPerDayToFinishIn(60, 6236))
        assertEquals(70, ayahsPerDayToFinishIn(90, 6236))
        assertEquals(18, ayahsPerDayToFinishIn(365, 6236))
        assertEquals(6236, ayahsPerDayToFinishIn(1, 6236))
    }

    @Test
    fun numbersAreWrittenWithCommasBetweenThousands() {
        assertEquals("6,236", withThousands(6236))
        assertEquals("208", withThousands(208))
        assertEquals("1,000", withThousands(1000))
        assertEquals("0", withThousands(0))
    }
}
