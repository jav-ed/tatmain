package com.example.quran.core.prayer.call

import androidx.datastore.preferences.core.stringSetPreferencesKey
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

    @Test
    fun retiringARecordingKeepsTheNoticeAndNeverEnablesAnOffPrayer() = runBlocking {
        val store = SettingsStore(newDataStore()).call
        val old = CallSettings(defaultVoiceId = "shalqar-2014", favouriteVoices = setOf("shalqar-2014", "makkah-2013", "atcovi"))
            .withVoice(Prayer.DHUHR, "shalqar-2014").withVoice(Prayer.ASR, "aladhan-a7")
            .withVoice(Prayer.MAGHRIB, "makkah-2013")
            .withEnabled(Prayer.ASR, false).withVoice(Prayer.ISHA, "aladhan-a9").withVoice(Prayer.FAJR, "malmo-2012")
        store.save(old)
        val current = store.load()
        assertEquals(CallSettings().defaultVoiceId, current.defaultVoiceId)
        assertEquals(setOf("atcovi"), current.favouriteVoices)
        assertEquals(setOf(Prayer.DHUHR, Prayer.MAGHRIB, Prayer.ISHA), current.retiredChoices)
        assertEquals(CallKind.Notice, current.kindOf(Prayer.MAGHRIB))
        assertEquals(CallKind.Notice, current.kindOf(Prayer.DHUHR))
        assertEquals(CallKind.Off, current.kindOf(Prayer.ASR))
        assertEquals(mapOf(Prayer.FAJR to "malmo-2012"), current.voiceIds)
        store.save(current)
        assertEquals(current, store.load())
        val chosen = current.withVoice(Prayer.ISHA, "atcovi").withEnabled(Prayer.DHUHR, false)
        assertEquals(setOf(Prayer.MAGHRIB), chosen.retiredChoices)
        assertEquals(emptySet(), chosen.withVoice(Prayer.MAGHRIB, "aladhan-a11").retiredChoices)
    }

    @Test
    fun favouritesAreSeparateFromPrayerAssignments() = runBlocking {
        val store = SettingsStore(newDataStore()).call
        store.save(CallSettings().toggleFavourite("atcovi"))
        val loaded = store.load()
        assertEquals(setOf("atcovi"), loaded.favouriteVoices)
        assertEquals(CallSettings(), loaded.toggleFavourite("atcovi"))
    }

    @Test
    fun retiredDownloadsCannotResumeAndUnrelatedRequestsArePreserved() {
        val root = kotlin.io.path.createTempDirectory("retired-recordings").toFile()
        try {
            val store = com.example.quran.core.download.install.DownloadStore(root.absolutePath)
            val unrelated = listOf("adhan:atcovi", "adhan:unknown", "audio:aladhan-a4")
            store.saveQueue(unrelated + listOf("adhan:aladhan-a4", "adhan:aladhan-a7", "adhan:aladhan-a9", "adhan:makkah-2013", "adhan:shalqar-2014"))
            assertEquals(unrelated, store.savedQueue())
            val before = listOf("adhan/shalqar-2014.webm", "ready/adhan_shalqar-2014.ok", ".staging/adhan_shalqar-2014/0.part")
            val retained = File(root, "Downloads/adhan/atcovi.mp3")
            before.forEach { File(root, "Downloads/$it").apply { parentFile.mkdirs(); writeText("old") } }
            retained.writeText("kept")
            runBlocking { repeat(2) { store.removeWithdrawnAdhan() } }
            assertEquals("kept", retained.readText())
            assertEquals(emptyList(), before.filter { File(root, "Downloads/$it").exists() })
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun aNewDefaultPreservesOffQuietAndIndividuallyChosenCalls() = runBlocking {
        val store = SettingsStore(newDataStore()).call
        val first = store.load()
        assertEquals("aladhan-a1", first.defaultVoiceId)
        assertEquals(CallSettings.REGULAR, CallSettings.CALLED.filter { first.initialVoice(it) != null })
        val saved = first.with(Prayer.DHUHR, CallKind.Notice).withEnabled(Prayer.DHUHR, false)
            .withVoice(Prayer.FAJR, "aladhan-a1").withVoice(Prayer.ASR, "atcovi").withEnabled(Prayer.ASR, false)
            .copy(defaultVoiceId = "aladhan-a2")
        store.save(saved)
        val restored = store.load()
        assertEquals(saved, restored)
        assertEquals(listOf(Prayer.MAGHRIB, Prayer.ISHA), CallSettings.CALLED.filter { restored.initialVoice(it) != null })
        assertEquals(CallKind.Notice, restored.withEnabled(Prayer.DHUHR, true).kindOf(Prayer.DHUHR))
        assertEquals("atcovi", restored.withEnabled(Prayer.ASR, true).voiceIds[Prayer.ASR])
    }

    @Test
    fun versionTwoKeepsAllAssignmentsAndVersionThreeRequiresBothFields() = runBlocking<Unit> {
        val data = newDataStore()
        val store = SettingsStore(data).call
        val settings = CallSettings().withVoice(Prayer.FAJR, "malmo-2012").with(Prayer.ASR, CallKind.Notice)
        store.save(settings)
        data.edit { it.remove(stringPreferencesKey("call_default_voice")) }
        assertFailsWith<IllegalStateException> { store.load() }
        data.edit {
            it[intPreferencesKey("call_schema")] = 2
            it.remove(stringSetPreferencesKey("call_quiet_when_off"))
        }
        assertEquals(settings, store.load())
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
