package com.example.quran.core.prayer.call

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.settings.SettingsStore
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The choices for the call to prayer: what is saved comes back, nothing saved is every call off, broken data stops the load. */
class CallSettingsStoreTest {
    private fun newDataStore(): DataStore<Preferences> {
        val file = File.createTempFile("calls", ".preferences_pb").apply { delete(); deleteOnExit() }
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }

    private val chosen = CallSettings().with(Prayer.FAJR, CallKind.Notice).with(Prayer.MAGHRIB, CallKind.Notice).copy(reminderMinutes = 15)

    @Test
    fun aFirstLaunchHasEveryCallOff() = runBlocking {
        val saved = SettingsStore(newDataStore()).call.load()
        assertEquals(CallSettings(), saved)
        assertEquals(false, saved.anyOn)
    }

    @Test
    fun whatIsSavedComesBackUnchangedFromAnotherStoreOnTheSameFile() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).call.save(chosen)
        assertEquals(chosen, SettingsStore(dataStore).call.load())
    }

    @Test
    fun aPartOfTheChoicesOrAKindThatNoLongerExistsStopsTheLoad() = runBlocking<Unit> {
        val partial = newDataStore()
        partial.edit { it[stringPreferencesKey("call_kinds")] = "Off,Off,Off,Off,Off" }
        assertFailsWith<IllegalStateException> { SettingsStore(partial).call.load() }

        val unknown = newDataStore()
        unknown.edit { it[stringPreferencesKey("call_kinds")] = "Off,Off,UnknownKind,Off,Off"; it[intPreferencesKey("call_reminder_minutes")] = 0 }
        assertFailsWith<IllegalArgumentException> { SettingsStore(unknown).call.load() }

        val wrongCount = newDataStore()
        wrongCount.edit { it[stringPreferencesKey("call_kinds")] = "Off,Off"; it[intPreferencesKey("call_reminder_minutes")] = 0 }
        assertFailsWith<IllegalStateException> { SettingsStore(wrongCount).call.load() }
    }

    /** Benefit 9/10: migration must never turn a previously quiet prayer into audio, and partial new schemas must be loud. */
    @Test
    fun legacyNoticesMigrateButPartialAdhanChoicesNeverDefaultToAQuietCall() = runBlocking<Unit> {
        val legacy = newDataStore()
        legacy.edit { it[stringPreferencesKey("call_kinds")] = "Notice,Off,Off,Off,Off"; it[intPreferencesKey("call_reminder_minutes")] = 10 }
        val before = SettingsStore(legacy).call.load()
        assertEquals(CallKind.Notice, before.kindOf(Prayer.FAJR))
        assertEquals(emptyMap(), before.voiceIds)
        val adhan = before.withVoice(Prayer.DHUHR, "adam-synagda").withVoice(Prayer.ASR, "atcovi")
            .copy(volume = com.example.quran.core.prayer.adhan.AdhanVolume.Media)
        SettingsStore(legacy).call.save(adhan)
        assertEquals(adhan, SettingsStore(legacy).call.load())
        legacy.edit { it.remove(stringPreferencesKey("call_volume")) }
        assertFailsWith<IllegalStateException> { SettingsStore(legacy).call.load() }
    }
}
