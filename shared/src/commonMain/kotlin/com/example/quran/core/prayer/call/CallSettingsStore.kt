package com.example.quran.core.prayer.call

import com.example.quran.core.prayer.model.Prayer
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.quran.core.prayer.adhan.AdhanVoices
import kotlinx.coroutines.flow.first

/**
 * The choices for the call to prayer, in the same small file as the other choices, under keys of their own. Nothing saved is the first launch and gives [CallSettings] with every
 * call off. Once anything is saved both values are there: a part of them, a kind that no longer exists or the wrong number of kinds is broken data and stops the load.
 */
class CallSettingsStore(private val dataStore: DataStore<Preferences>) {

    suspend fun load(): CallSettings {
        val saved = dataStore.data.first()
        val hasDefaults = DEFAULT in saved || QUIET in saved
        val present = KEYS.count { it in saved }
        if (present == 0) {
            check(!hasDefaults && FAVOURITES !in saved && RETIRED !in saved && VERSION !in saved && VOICES !in saved && VOLUME !in saved) { "Adhan fields exist without the saved call choices" }
            return CallSettings()
        }
        check(present == KEYS.size) { "The saved choices for the call to prayer are incomplete ($present of ${KEYS.size} values)" }
        val kinds = saved[KINDS]!!.split(',').map { CallKind.valueOf(it) }
        check(kinds.size == CallSettings.CALLED.size) { "The saved calls are ${kinds.size} kinds, there are ${CallSettings.CALLED.size} prayers with a call (${CallSettings.CALLED})" }
        val version = saved[VERSION]
        // Explicit migration of the old notice-only schema, not a fallback for partial new data.
        if (version == null) {
            check(!hasDefaults && FAVOURITES !in saved && RETIRED !in saved && VOICES !in saved && VOLUME !in saved && CallKind.Adhan !in kinds) { "Legacy call settings contain new adhan fields without a schema version" }
            return CallSettings(CallSettings.CALLED.zip(kinds).toMap(), saved[REMINDER]!!)
        }
        val validDefaults = when (version) {
            2 -> !hasDefaults
            3 -> DEFAULT in saved && QUIET in saved
            else -> false
        }
        check(validDefaults && VOICES in saved && VOLUME in saved) { "Incomplete/unsupported adhan settings schema: version=$version" }
        val voices = saved[VOICES]!!.split(',').also { check(it.size == CallSettings.CALLED.size) { "Saved adhan voices must have one slot per prayer" } }
        // A retired default resets only the suggestion for future choices. Existing calls migrate separately.
        val defaultId = if (version == 2) AdhanVoices.DEFAULT_ID else saved[DEFAULT]!!
        val original = CallSettings(CallSettings.CALLED.zip(kinds).toMap(), saved[REMINDER]!!,
            CallSettings.CALLED.zip(voices).filter { it.second.isNotEmpty() }.toMap(), com.example.quran.core.prayer.adhan.AdhanVolume.valueOf(saved[VOLUME]!!),
            saved[FAVOURITES].orEmpty() - AdhanVoices.retired,
            saved[RETIRED].orEmpty().mapTo(mutableSetOf(), Prayer::valueOf),
            defaultVoiceId = if (defaultId in AdhanVoices.retired) AdhanVoices.DEFAULT_ID else defaultId,
            quietWhenOff = if (version == 2) emptySet() else saved[QUIET]!!.mapTo(mutableSetOf(), Prayer::valueOf))
        // Preserve the request for a notice. Never play a replacement or turn a disabled prayer on.
        val removed = original.voiceIds.filterValues { it in AdhanVoices.retired }.keys
        if (removed.isEmpty()) return original
        val active = removed.filter { original.kindOf(it) == CallKind.Adhan }
        return original.copy(
            kinds = original.kinds + active.associateWith { CallKind.Notice },
            voiceIds = original.voiceIds - removed,
            retiredChoices = original.retiredChoices + active,
            quietWhenOff = original.quietWhenOff + removed.filter { original.kindOf(it) == CallKind.Off },
        )
    }

    suspend fun save(settings: CallSettings) {
        dataStore.edit { saved ->
            saved[KINDS] = CallSettings.CALLED.joinToString(",") { settings.kindOf(it).name }
            saved[REMINDER] = settings.reminderMinutes
            saved[VERSION] = 3
            saved[DEFAULT] = settings.defaultVoiceId
            saved[QUIET] = settings.quietWhenOff.mapTo(mutableSetOf()) { it.name }
            saved[VOICES] = CallSettings.CALLED.joinToString(",") { settings.voiceIds[it].orEmpty() }
            saved[VOLUME] = settings.volume.name
            saved[FAVOURITES] = settings.favouriteVoices
            saved[RETIRED] = settings.retiredChoices.mapTo(mutableSetOf()) { it.name }
        }
    }

    private companion object {
        val KINDS = stringPreferencesKey("call_kinds")
        val REMINDER = intPreferencesKey("call_reminder_minutes")
        val KEYS = listOf(KINDS, REMINDER)
        val VERSION = intPreferencesKey("call_schema")
        val VOICES = stringPreferencesKey("call_voices")
        val FAVOURITES = stringSetPreferencesKey("call_favourite_voices")
        val RETIRED = stringSetPreferencesKey("call_retired_choices")
        val DEFAULT = stringPreferencesKey("call_default_voice")
        val QUIET = stringSetPreferencesKey("call_quiet_when_off")
        val VOLUME = stringPreferencesKey("call_volume")
    }
}
