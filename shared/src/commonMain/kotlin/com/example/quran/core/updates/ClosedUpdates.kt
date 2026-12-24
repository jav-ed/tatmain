package com.example.quran.core.updates

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first

/** The newer versions whose offer the reader closed ([Update.key]). Such a version is not offered again while reading and still waits in Downloads; the next version is offered anew. */
class ClosedUpdates(private val store: DataStore<Preferences>) {
    suspend fun load(): Set<String> = store.data.first()[CLOSED] ?: emptySet()

    suspend fun save(keys: Set<String>) { store.edit { it[CLOSED] = keys } }

    private companion object { val CLOSED = stringSetPreferencesKey("closed_updates_v1") }
}
