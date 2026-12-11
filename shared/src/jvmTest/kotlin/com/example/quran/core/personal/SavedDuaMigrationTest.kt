package com.example.quran.core.personal

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.db.PersonalDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The migration 2.sqm (the duas the reader saved) on the committed snapshot of schema version 2, the database a phone that has the app today holds: the table is added and what the reader already saved stays.
 * The build checks that the migrations lead to the schema of the .sq files (verifySqlDelightMigration); this proves the step on a database that has data in it.
 */
class SavedDuaMigrationTest {
    @Test
    fun aDatabaseOfVersionTwoGainsTheTableAndKeepsItsSavedPlaces() = runBlocking {
        // The test runs in the folder of the shared module.
        val snapshot = File("src/commonMain/sqldelight/databases/2.db")
        check(snapshot.exists()) { "The committed snapshot of schema version 2 is not at ${snapshot.absolutePath}: this test runs in the folder of the shared module" }
        val database = File.createTempFile("personal-v2-", ".db").apply { deleteOnExit() }
        snapshot.copyTo(database, overwrite = true)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${database.absolutePath}")
        driver.execute(null, "INSERT INTO saved_passage (surah, first_ayah, last_ayah, updated_at, deleted) VALUES (2, 255, 255, 1000, 0)", 0)

        PersonalDatabase.Schema.migrate(driver, 2L, PersonalDatabase.Schema.version)

        val data = SqlPersonalData(PersonalDatabase(driver))
        assertEquals(setOf(SavedPassage(AyahRef(2, 255), AyahRef(2, 255))), data.savedPassages())
        data.setDuaSaved("first", true)
        assertEquals(listOf("first"), data.savedDuas().first())
        assertEquals(3L, PersonalDatabase.Schema.version)
    }
}
