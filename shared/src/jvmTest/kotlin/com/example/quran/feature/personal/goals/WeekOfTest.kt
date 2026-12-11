package com.example.quran.feature.personal.goals

import com.example.quran.core.calendar.WeekStart
import com.example.quran.core.time.CalendarDay
import kotlin.test.Test
import kotlin.test.assertEquals

/** The week row of the reading goal: which seven days it shows, from which day, and what is marked on each. */
class WeekOfTest {
    // A Thursday, so the week has days behind it and days to come whichever day the week begins on.
    private val thursday = CalendarDay(2026, 10, 15).epochDay

    @Test
    fun aWeekThatBeginsOnMondayHoldsTheDaysAroundThursdayInOrder() {
        val week = weekOf(thursday, WeekStart.Monday, perDay = 10, days = emptyMap())

        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7), week.map { it.isoDay })
        assertEquals(listOf(false, false, false, true, false, false, false), week.map { it.isToday })
        assertEquals(listOf(false, false, false, false, true, true, true), week.map { it.isFuture })
    }

    @Test
    fun aWeekThatBeginsOnSaturdayStartsFiveDaysBeforeThursdayAndEndsOnFriday() {
        val week = weekOf(thursday, WeekStart.Saturday, perDay = 10, days = emptyMap())

        assertEquals(listOf(6, 7, 1, 2, 3, 4, 5), week.map { it.isoDay })
        assertEquals(6, week.indexOfFirst { it.isFuture })
        assertEquals(5, week.indexOfFirst { it.isToday })
    }

    @Test
    fun whenTheWeekBeginsOnTheDayItIsTodayIsTheFirstDay() {
        val sunday = CalendarDay(2026, 10, 18).epochDay
        val week = weekOf(sunday, WeekStart.Sunday, perDay = 10, days = emptyMap())

        assertEquals(0, week.indexOfFirst { it.isToday })
        assertEquals(true, week.drop(1).all { it.isFuture })
    }

    @Test
    fun aDayIsReadWhenThePortionIsMarkedPartWhenSomeIsAndOpenOtherwise() {
        val marks = mapOf(thursday - 3 to 10, thursday - 2 to 25, thursday - 1 to 4)
        val week = weekOf(thursday, WeekStart.Monday, perDay = 10, days = marks)

        assertEquals(listOf(DayMark.Read, DayMark.Read, DayMark.Part, DayMark.Open, DayMark.Open, DayMark.Open, DayMark.Open), week.map { it.mark })
    }

    @Test
    fun theDaysOfAnotherWeekAreNotShown() {
        val week = weekOf(thursday, WeekStart.Monday, perDay = 10, days = mapOf(thursday - 7 to 10, thursday + 7 to 10))

        assertEquals(List(7) { DayMark.Open }, week.map { it.mark })
    }
}
