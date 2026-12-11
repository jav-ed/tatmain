package com.example.quran.core.personal

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.quran.core.personal.db.PersonalDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** The reading goal in the reader's database (feature P6): one goal, the days marked for it, what a new goal does to them, and how both travel in a backup. */
class ReadingGoalDataTest {
    private class Phone {
        var time = 1_000L
        val data = SqlPersonalData(PersonalDatabase(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = PersonalDatabase.Schema)), now = { time })
        fun later(): Phone = apply { time += 1_000L }
    }

    private val phone = Phone()
    private val data get() = phone.data
    private val goal = ReadingGoal(ayahsPerDay = 100, startIndex = 7, startedOn = 20_000)

    @Test
    fun withNoGoalThereIsNoGoalAndNoDays() = runBlocking {
        assertNull(data.readingGoal().first())
        assertEquals(emptyMap(), data.readingDays().first())
    }

    @Test
    fun aGoalComesBackAndDaysCanBeMarkedChangedAndTakenAway() = runBlocking {
        data.setReadingGoal(goal)
        assertEquals(goal, data.readingGoal().first())

        data.setReadingDay(20_000, 100)
        data.setReadingDay(20_001, 40)
        assertEquals(mapOf(20_000L to 100, 20_001L to 40), data.readingDays().first())

        phone.later()
        data.setReadingDay(20_001, 90)
        assertEquals(90, data.readingDays().first().getValue(20_001))

        data.setReadingDay(20_000, 0)
        assertEquals(mapOf(20_001L to 90), data.readingDays().first())
        // The day taken away stays as a mark, so a backup carries the removal.
        assertEquals(true, data.snapshot().readingDays.single { it.day == 20_000L }.deleted)
    }

    @Test
    fun aDayCanOnlyBeMarkedWhileThereIsAGoal() = runBlocking<Unit> {
        assertFailsWith<IllegalStateException> { data.setReadingDay(20_000, 10) }
        data.setReadingGoal(goal)
        data.clearReadingGoal()
        assertFailsWith<IllegalStateException> { data.setReadingDay(20_000, 10) }
    }

    @Test
    fun aNewGoalTakesTheDaysOfTheOldOneAway() = runBlocking {
        data.setReadingGoal(goal)
        data.setReadingDay(20_000, 100)
        phone.later()

        data.setReadingGoal(goal.copy(ayahsPerDay = 10))

        assertEquals(10, data.readingGoal().first()?.ayahsPerDay)
        assertEquals(emptyMap(), data.readingDays().first())
    }

    @Test
    fun clearingTheGoalTakesGoalAndDaysAway() = runBlocking {
        data.setReadingGoal(goal)
        data.setReadingDay(20_000, 100)
        phone.later()

        data.clearReadingGoal()

        assertNull(data.readingGoal().first())
        assertEquals(emptyMap(), data.readingDays().first())
        // Clearing when there is none is fine.
        data.clearReadingGoal()
    }

    @Test
    fun aGoalAndItsDaysTravelInABackupAndTheNewerChangeWins() = runBlocking {
        data.setReadingGoal(goal)
        data.setReadingDay(20_000, 100)
        val other = Phone()
        other.data.merge(data.snapshot())
        assertEquals(goal, other.data.readingGoal().first())
        assertEquals(mapOf(20_000L to 100), other.data.readingDays().first())

        // The first phone changes the goal later, the second still has the old one: merging the newer into the older brings the change over.
        phone.later()
        data.setReadingGoal(goal.copy(ayahsPerDay = 25))
        other.data.merge(data.snapshot())
        assertEquals(25, other.data.readingGoal().first()?.ayahsPerDay)
        assertEquals(emptyMap(), other.data.readingDays().first())

        // Merging the older snapshot back changes nothing.
        val older = Phone()
        older.data.setReadingGoal(goal)
        assertEquals(0, other.data.merge(older.data.snapshot()))
    }

    @Test
    fun aBackupRowThatMakesNoSenseRefusesTheWholeMerge() = runBlocking {
        assertFailsWith<IllegalArgumentException> { data.merge(PersonalSnapshot(readingGoals = listOf(ReadingGoalRow(0, 0, 1, 5, false)))) }
        assertFailsWith<IllegalArgumentException> { data.merge(PersonalSnapshot(readingGoals = listOf(ReadingGoalRow(10, -1, 1, 5, false)))) }
        assertFailsWith<IllegalArgumentException> { data.merge(PersonalSnapshot(readingDays = listOf(ReadingDayRow(1, 0, 5, false)))) }
        assertNull(data.readingGoal().first())
    }
}
