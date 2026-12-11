package com.example.quran.core.download.policy

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first

/** One new key: older installations keep their existing unrestricted download behavior until the reader chooses Wi-Fi only. */
class DownloadSettingsStore(private val store: DataStore<Preferences>) {
    suspend fun loadWifiOnly(): Boolean = store.data.first()[WIFI_ONLY] ?: false
    suspend fun saveWifiOnly(value: Boolean) { store.edit { it[WIFI_ONLY] = value } }

    private companion object { val WIFI_ONLY = booleanPreferencesKey("downloads_wifi_only") }
}
