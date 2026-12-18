package com.example.quran.core.release

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val CHECKED = longPreferencesKey("github_checked_day")
private val LATEST = stringPreferencesKey("github_latest_version")
private val SHOWN = stringPreferencesKey("github_notice_shown")

/** Read at most once per day. A version found while reading waits for the home screen. */
class UpdateStore(private val prefs: DataStore<Preferences>) {
    suspend fun available(current: String, day: Long, fetch: suspend () -> String?): String? {
        val installed = versionCode(current)
        val before = prefs.data.first()
        if (before[CHECKED] != day) {
            val result = fetch()
            prefs.edit { values ->
                values[CHECKED] = day
                if (result != null) values[LATEST] = result
            }
        }
        val saved = prefs.data.first()
        return saved[LATEST]?.takeIf { versionCode(it) > installed && it != saved[SHOWN] }
    }

    /**
     * The newer version that was last found, whether or not its notice was shown, or null. About the app keeps a line for it after the reader put the notice
     * aside, so a "Not now" never hides the update until the next one (owner, 2026-12-18).
     */
    fun waiting(current: String): Flow<String?> {
        val installed = versionCode(current)
        return prefs.data.map { saved -> saved[LATEST]?.takeIf { versionCode(it) > installed } }
    }

    suspend fun markShown(version: String) {
        prefs.edit { it[SHOWN] = version }
    }
}
