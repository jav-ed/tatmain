package com.example.quran.core.contact

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey

private val FIRST_DAY = longPreferencesKey("feedback_first_day")
private val INVITED = booleanPreferencesKey("feedback_invited")

class FeedbackStore(private val dataStore: DataStore<Preferences>) {
    // Feedback stays separate from reading choices and backups. Only an idle home can claim the one invitation.
    suspend fun claim(day: Long, onHome: Boolean): Boolean {
        var claimed = false
        dataStore.edit { saved ->
            val start = saved[FIRST_DAY]
            if (start == null) {
                saved[FIRST_DAY] = day
            } else if (onHome && day - start >= 3 && saved[INVITED] != true) {
                saved[INVITED] = true
                claimed = true
            }
        }
        return claimed
    }
}
