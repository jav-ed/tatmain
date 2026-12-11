package com.example.quran.core.prayer.call

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

/**
 * The choices for the call to prayer, in the same small file as the other choices, under keys of their own. Nothing saved is the first launch and gives [CallSettings] with every
 * call off. Once anything is saved both values are there: a part of them, a kind that no longer exists or the wrong number of kinds is broken data and stops the load.
 */
class CallSettingsStore(private val dataStore: DataStore<Preferences>) {

    suspend fun load(): CallSettings {
        val saved = dataStore.data.first()
        val present = KEYS.count { it in saved }
        if (present == 0) {
            check(VERSION !in saved && VOICES !in saved && VOLUME !in saved) { "Adhan fields exist without the saved call choices" }
            return CallSettings()
        }
        check(present == KEYS.size) { "The saved choices for the call to prayer are incomplete ($present of ${KEYS.size} values)" }
        val kinds = saved[KINDS]!!.split(',').map { CallKind.valueOf(it) }
        check(kinds.size == CallSettings.CALLED.size) { "The saved calls are ${kinds.size} kinds, there are ${CallSettings.CALLED.size} prayers with a call (${CallSettings.CALLED})" }
        val version = saved[VERSION]
        // Explicit migration of the old notice-only schema, not a fallback for partial new data.
        if (version == null) {
            check(VOICES !in saved && VOLUME !in saved && CallKind.Adhan !in kinds) { "Legacy call settings contain new adhan fields without a schema version" }
            return CallSettings(CallSettings.CALLED.zip(kinds).toMap(), saved[REMINDER]!!)
        }
        check(version == 2 && VOICES in saved && VOLUME in saved) { "Incomplete/unsupported adhan settings schema: version=$version" }
        val voices = saved[VOICES]!!.split(',').also { check(it.size == CallSettings.CALLED.size) { "Saved adhan voices must have one slot per prayer" } }
        return CallSettings(CallSettings.CALLED.zip(kinds).toMap(), saved[REMINDER]!!,
            CallSettings.CALLED.zip(voices).filter { it.second.isNotEmpty() }.toMap(), com.example.quran.core.prayer.adhan.AdhanVolume.valueOf(saved[VOLUME]!!))
    }

    suspend fun save(settings: CallSettings) {
        dataStore.edit { saved ->
            saved[KINDS] = CallSettings.CALLED.joinToString(",") { settings.kindOf(it).name }
            saved[REMINDER] = settings.reminderMinutes
            saved[VERSION] = 2
            saved[VOICES] = CallSettings.CALLED.joinToString(",") { settings.voiceIds[it].orEmpty() }
            saved[VOLUME] = settings.volume.name
        }
    }

    private companion object {
        val KINDS = stringPreferencesKey("call_kinds")
        val REMINDER = intPreferencesKey("call_reminder_minutes")
        val KEYS = listOf(KINDS, REMINDER)
        val VERSION = intPreferencesKey("call_schema")
        val VOICES = stringPreferencesKey("call_voices")
        val VOLUME = stringPreferencesKey("call_volume")
    }
}
