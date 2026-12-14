package com.example.quran.core.prayer

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.prayer.model.Madhab
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.model.Shafaq
import com.example.quran.core.prayer.place.PrayerPlace
import kotlinx.coroutines.flow.first
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.SettingsStore
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The prayer times choices: what is written comes back, the first launch has a default method, the place can be taken out of the file, broken data stops the load. */
class PrayerSettingsStoreTest {
    private fun newDataStore(): DataStore<Preferences> {
        val file = File.createTempFile("reading", ".preferences_pb").apply { delete(); deleteOnExit() }
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }

    private val chosen = PrayerSettings(
        place = PrayerPlace("Riyadh", "Saudi Arabia", Coordinates(24.6333, 46.7167), "Asia/Riyadh"),
        method = CalculationMethod.Karachi,
        madhab = Madhab.HANAFI,
        highLatitudeRule = HighLatitudeRule.SEVENTH_OF_THE_NIGHT,
        adjustments = PrayerAdjustments(fajr = -2, sunrise = 0, dhuhr = 3, asr = 0, maghrib = 1, isha = 5),
        shafaq = Shafaq.AHMER,
        clock = ClockStyle.Hours12,
        polar = PolarChoice.Parallel48,
    )

    @Test
    fun aFirstLaunchHasKarachiButNoPlace() = runBlocking {
        val saved = SettingsStore(newDataStore()).prayer.load()
        assertEquals(PrayerSettings(), saved)
        assertNull(saved.place)
        assertEquals(CalculationMethod.Karachi, saved.method)
    }

    @Test
    fun whatIsSavedComesBackUnchangedFromAnotherStoreOnTheSameFile() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).prayer.save(chosen)
        assertEquals(chosen, SettingsStore(dataStore).prayer.load())
    }

    @Test
    fun aPlaceTypedInByItsCoordinatesHasNoCountry() = runBlocking {
        val typed = chosen.copy(place = PrayerPlace("My street", null, Coordinates(-33.8688, 151.2093), "Australia/Sydney"))
        val store = SettingsStore(newDataStore()).prayer
        store.save(chosen)
        store.save(typed)
        assertEquals(typed, store.load())
        assertNull(store.load().place!!.country, "the country of the earlier place is gone")
    }

    @Test
    fun removingThePlaceTakesItsKeysOutOfTheFileAndKeepsTheRest() = runBlocking {
        val dataStore = newDataStore()
        val store = SettingsStore(dataStore).prayer
        store.save(chosen)
        store.save(chosen.copy(place = null))
        assertEquals(chosen.copy(place = null), store.load())
        val keys = dataStore.data.first().asMap().keys.map { it.name }
        assertTrue(keys.none { it.startsWith("prayer_place") }, "the place is still in the file: $keys")
    }

    @Test
    fun anOlderPlaceWithoutAMethodGetsKarachiAndAnExplicitChoiceSurvivesSaving() = runBlocking {
        val dataStore = newDataStore()
        val store = SettingsStore(dataStore).prayer
        val explicit = chosen.copy(method = CalculationMethod.MuslimWorldLeague)
        store.save(explicit)
        dataStore.edit { it.remove(stringPreferencesKey("prayer_method")) }
        assertEquals(chosen, store.load())
        store.save(explicit)
        assertEquals(explicit, store.load())
    }

    @Test
    fun theReadingSettingsAndThePrayerChoicesShareAFileWithoutTouchingEachOther() = runBlocking {
        val dataStore = newDataStore()
        val store = SettingsStore(dataStore)
        store.saveSettings(ReadingSettings(arabicSize = 41f))
        store.prayer.save(chosen)
        store.saveSettings(ReadingSettings(arabicSize = 42f))
        assertEquals(42f, store.load().settings.arabicSize)
        assertEquals(chosen, store.prayer.load())
    }

    @Test
    fun aPartOfThePlaceStopsTheLoadWithTheCount() {
        val dataStore = newDataStore()
        runBlocking {
            SettingsStore(dataStore).prayer.save(chosen)
            dataStore.edit { it.remove(stringPreferencesKey("prayer_place_zone")) }
        }
        val error = assertFailsWith<IllegalStateException> { runBlocking { SettingsStore(dataStore).prayer.load() } }
        assertTrue("incomplete (3 of 4" in error.message!!, error.message)
    }

    @Test
    fun aPlaceOutsideTheGlobeStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking {
            SettingsStore(dataStore).prayer.save(chosen)
            dataStore.edit { it[doublePreferencesKey("prayer_place_latitude")] = 123.0 }
        }
        assertFailsWith<IllegalArgumentException> { runBlocking { SettingsStore(dataStore).prayer.load() } }
    }

    @Test
    fun aMethodOrAnAdjustmentThatDoesNotFitStopsTheLoad() {
        val methodStore = newDataStore()
        runBlocking {
            SettingsStore(methodStore).prayer.save(chosen)
            methodStore.edit { it[stringPreferencesKey("prayer_method")] = "NoSuchMethod" }
        }
        assertFailsWith<IllegalArgumentException> { runBlocking { SettingsStore(methodStore).prayer.load() } }

        val adjustmentStore = newDataStore()
        runBlocking {
            SettingsStore(adjustmentStore).prayer.save(chosen)
            adjustmentStore.edit { it[stringPreferencesKey("prayer_adjustments")] = "1,2,3" }
        }
        val error = assertFailsWith<IllegalStateException> { runBlocking { SettingsStore(adjustmentStore).prayer.load() } }
        assertTrue("3 numbers, there are six" in error.message!!, error.message)
    }

    @Test
    fun somePrayerKeysWithoutTheRestIsBrokenData() {
        val dataStore = newDataStore()
        runBlocking { dataStore.edit { it[stringPreferencesKey("prayer_method")] = CalculationMethod.Karachi.name } }
        assertFailsWith<IllegalStateException> { runBlocking { SettingsStore(dataStore).prayer.load() } }
    }
}
