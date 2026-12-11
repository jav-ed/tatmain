package com.example.quran.core.calendar.notices

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** One versioned key in the existing store; older installations explicitly migrate to no notices. */
class CalendarNoticeStore(private val store: DataStore<Preferences>) {
    fun observe() = store.data.map { CalendarNoticeSettings(it[DAYS] ?: emptySet()) }.distinctUntilChanged()
    suspend fun load(): CalendarNoticeSettings = observe().first()
    suspend fun save(settings: CalendarNoticeSettings) { store.edit { it[DAYS] = settings.enabledIds } }

    private companion object { val DAYS = stringSetPreferencesKey("calendar_notice_days_v1") }
}
