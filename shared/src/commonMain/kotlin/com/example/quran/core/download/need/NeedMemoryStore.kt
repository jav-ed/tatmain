package com.example.quran.core.download.need

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first

/** One new key in the existing preferences file: a reader who never declined an ask has none, which is an empty memory, never a broken file. */
class NeedMemoryStore(private val store: DataStore<Preferences>) {
    suspend fun load(): NeedMemory = NeedMemory(store.data.first()[DECLINED] ?: emptySet())
    suspend fun save(memory: NeedMemory) { store.edit { it[DECLINED] = memory.declined } }

    private companion object { val DECLINED = stringSetPreferencesKey("download_asks_declined_v1") }
}
