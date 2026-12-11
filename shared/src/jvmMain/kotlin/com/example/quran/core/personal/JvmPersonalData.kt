package com.example.quran.core.personal

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.example.quran.core.personal.db.PersonalDatabase

/**
 * The reader's own data on the JVM, for the desktop tool, the offscreen tool and the tests: in the SQLite file at [file], or in memory
 * (gone when the process ends) when [file] is null. The tables are made when the file is new.
 */
fun createJvmPersonalData(file: String? = null): PersonalData {
    val url = if (file == null) JdbcSqliteDriver.IN_MEMORY else "jdbc:sqlite:$file"
    return SqlPersonalData(PersonalDatabase(JdbcSqliteDriver(url, schema = PersonalDatabase.Schema)))
}
