package com.example.quran.core.personal

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.quran.core.personal.db.PersonalDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The duas the reader saved, in the reader's database (block Z-D14 of the duas redesign): saved and taken out, the newest first, a dua of a list this build does not hold, and how they travel in a backup, a backup
 * made before they existed included. Ids are plain made-up words; no text of the Quran is used.
 */
class SavedDuaDataTest {
    private class Phone {
        var time = 1_000L
        val data = SqlPersonalData(PersonalDatabase(JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = PersonalDatabase.Schema)), now = { time })
        fun later(): Phone = apply { time += 1_000L }
    }

    private val phone = Phone()
    private val data get() = phone.data

    @Test
    fun nothingIsSavedAtFirst() = runBlocking {
        assertEquals(emptyList(), data.savedDuas().first())
    }

    @Test
    fun aSavedDuaComesBackNewestFirstAndOneTakenOutIsGone() = runBlocking {
        data.setDuaSaved("first", true)
        phone.later()
        data.setDuaSaved("second", true)
        phone.later()
        data.setDuaSaved("third", true)
        assertEquals(listOf("third", "second", "first"), data.savedDuas().first())

        phone.later()
        data.setDuaSaved("second", false)
        assertEquals(listOf("third", "first"), data.savedDuas().first())
        // The row stays as a mark with the time it was taken away, so a backup carries the removal.
        assertEquals(SavedDuaRow("second", 4_000L, deleted = true), data.snapshot().savedDuas.single { it.id == "second" })
    }

    @Test
    fun savingTwiceOrTakingOutWhatIsNotSavedChangesNothingAndKeepsTheOrder() = runBlocking {
        data.setDuaSaved("first", true)
        phone.later()
        data.setDuaSaved("second", true)
        phone.later()

        data.setDuaSaved("first", true)
        data.setDuaSaved("never-saved", false)

        assertEquals(listOf("second", "first"), data.savedDuas().first())
        assertEquals(listOf(SavedDuaRow("first", 1_000L, false), SavedDuaRow("second", 2_000L, false)), data.snapshot().savedDuas)
    }

    @Test
    fun aDuaTakenOutAndSavedAgainIsTheNewest() = runBlocking {
        data.setDuaSaved("first", true)
        phone.later()
        data.setDuaSaved("second", true)
        phone.later()
        data.setDuaSaved("first", false)
        phone.later()
        data.setDuaSaved("first", true)

        assertEquals(listOf("first", "second"), data.savedDuas().first())
    }

    @Test
    fun aDuaNeedsItsIdToBeSaved() = runBlocking<Unit> {
        assertFailsWith<IllegalArgumentException> { data.setDuaSaved(" ", true) }
        assertEquals(emptyList(), data.savedDuas().first())
    }

    @Test
    fun savedDuasTravelInABackupAndTheNewerChangeWins() = runBlocking {
        data.setDuaSaved("first", true)
        data.setDuaSaved("second", true)
        val other = Phone()
        assertEquals(2, other.data.merge(data.snapshot()))
        assertEquals(setOf("first", "second"), other.data.savedDuas().first().toSet())

        // The first phone takes one out later, the second still has it: merging the newer into the older brings the removal over.
        phone.later()
        data.setDuaSaved("second", false)
        assertEquals(1, other.data.merge(data.snapshot()))
        assertEquals(listOf("first"), other.data.savedDuas().first())

        // Merging the older snapshot back changes nothing.
        val older = Phone()
        older.data.setDuaSaved("second", true)
        assertEquals(0, other.data.merge(older.data.snapshot()))
        assertEquals(listOf("first"), other.data.savedDuas().first())
    }

    @Test
    fun aBackupMadeBeforeSavedDuasExistedStillReadsAndHoldsNone() = runBlocking {
        val old = PersonalSnapshot.fromText("""{"format":1}""")

        assertEquals(emptyList(), old.savedDuas)
        data.setDuaSaved("first", true)
        data.merge(old)
        assertEquals(listOf("first"), data.savedDuas().first())
        // What a backup writes today says so, so an older app refuses it and does not drop the duas without a word.
        assertTrue(data.snapshot().format > 1)
    }

    @Test
    fun aRowWithoutAnIdRefusesTheWholeBackupBeforeAnythingIsWritten() = runBlocking<Unit> {
        val broken = PersonalSnapshot(savedDuas = listOf(SavedDuaRow("fine", 1_000L, false), SavedDuaRow("", 1_000L, false)))

        assertFailsWith<IllegalArgumentException> { data.merge(broken) }
        assertEquals(emptyList(), data.savedDuas().first())
    }
}
