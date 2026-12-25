package com.example.quran.feature.personal.goals

import com.example.quran.core.model.words.Glance
import com.example.quran.core.personal.ReadingGoal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** What the reading goal says on the main menu: the words and the share of today's portion that is marked. */
class GoalGlanceTest {
    private val today = 20_000L
    private val goal = ReadingGoal(ayahsPerDay = 5, startIndex = 0, startedOn = today - 3)

    @Test
    fun withoutAGoalTheLineSaysWhatAGoalIs() {
        assertEquals(Glance(caption = "A gentle daily portion"), goalGlance(null, emptyMap(), today))
    }

    @Test
    fun theLineSaysHowManyAyahsOfTodaysPortionAreMarked() {
        val glance = goalGlance(goal, mapOf(today to 3, today - 1 to 5), today)

        assertEquals("3 of 5 ayat today", glance.caption)
        assertEquals(0.6f, glance.progress)
    }

    @Test
    fun aDayWithNothingMarkedIsAnEmptyRingAndNotAMissingOne() {
        assertEquals(0f, goalGlance(goal, mapOf(today - 1 to 5), today).progress)
    }

    @Test
    fun moreThanThePortionFillsTheDayAndNoMore() {
        assertEquals(1f, goalGlance(goal, mapOf(today to 12), today).progress)
    }

    @Test
    fun aPortionOfOneAyahIsSaidInTheSingular() {
        assertEquals("0 of 1 ayah today", goalGlance(ReadingGoal(1, 0, today), emptyMap(), today).caption)
    }

    @Test
    fun aShareOutsideZeroToOneIsRefusedWithTheNumber() {
        val error = assertFailsWith<IllegalArgumentException> { Glance(progress = 1.5f) }
        assertEquals("The progress of a glance is a share from 0 to 1, 1.5 was given", error.message)
    }
}
