package com.example.quran.core.audio.resting

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

/** Keeps the place of the recitation in the one preferences file. No place is the normal state: nothing was heard yet, or the last recitation was heard to its end or closed. */
class ListeningStore(private val store: DataStore<Preferences>) {
    suspend fun load(): ListeningPlace? = store.data.first()[PLACE]?.let(ListeningPlace::parse)

    suspend fun save(place: ListeningPlace) { store.edit { it[PLACE] = place.write() } }

    suspend fun forget() { store.edit { it.remove(PLACE) } }

    private companion object { val PLACE = stringPreferencesKey("listening_place") }
}
