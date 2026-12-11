package com.example.quran.core.calendar

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.calendar.count.HijriCount
import com.example.quran.core.settings.SettingsStore
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The calendar choices: what is written comes back, nothing saved gives the defaults (the Hijri date leads), broken data stops the load. */
class CalendarSettingsStoreTest {
    private fun newDataStore(): DataStore<Preferences> {
        val file = File.createTempFile("calendar", ".preferences_pb").apply { delete(); deleteOnExit() }
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }

    private val chosen = CalendarSettings(count = HijriCount.TabularCivil, adjustmentDays = -1, weekStart = WeekStart.Saturday)

    @Test
    fun aFirstLaunchHasTheDefaults() = runBlocking {
        assertEquals(CalendarSettings(), SettingsStore(newDataStore()).calendar.load())
        assertEquals(HijriCount.UmmAlQura, CalendarSettings().count)
        assertEquals(0, CalendarSettings().adjustmentDays)
        assertEquals(DateLead.Hijri, CalendarSettings().lead, "the Hijri date leads until the reader chooses otherwise")
    }

    @Test
    fun theCalendarThatLeadsIsKeptWithTheOtherChoices() = runBlocking {
        val dataStore = newDataStore()
        val gregorianFirst = chosen.copy(lead = DateLead.Gregorian)
        SettingsStore(dataStore).calendar.save(gregorianFirst)
        assertEquals(gregorianFirst, SettingsStore(dataStore).calendar.load())
    }

    @Test
    fun aFileSavedBeforeTheLeadWasAChoiceReadsAsTheDefault() = runBlocking {
        val dataStore = newDataStore()
        dataStore.edit {
            it[stringPreferencesKey("calendar_count")] = HijriCount.TabularCivil.name
            it[intPreferencesKey("calendar_adjustment_days")] = -1
            it[stringPreferencesKey("calendar_week_start")] = WeekStart.Saturday.name
        }
        assertEquals(chosen, SettingsStore(dataStore).calendar.load(), "the three older values are kept and the lead is the default")
    }

    @Test
    fun aLeadThatNoLongerExistsStopsTheLoad() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).calendar.save(chosen)
        dataStore.edit { it[stringPreferencesKey("calendar_lead")] = "Lunar" }
        val message = assertFailsWith<IllegalArgumentException> { SettingsStore(dataStore).calendar.load() }.message.orEmpty()
        assertTrue("Lunar" in message, message)
    }

    @Test
    fun whatIsSavedComesBackUnchangedFromAnotherStoreOnTheSameFile() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).calendar.save(chosen)
        assertEquals(chosen, SettingsStore(dataStore).calendar.load())
    }

    @Test
    fun theLastSaveWins() = runBlocking {
        val store = SettingsStore(newDataStore()).calendar
        store.save(chosen)
        store.save(chosen.copy(adjustmentDays = 2, weekStart = WeekStart.Sunday))
        assertEquals(CalendarSettings(HijriCount.TabularCivil, 2, WeekStart.Sunday), store.load())
    }

    @Test
    fun aPartOfTheBlockIsBrokenDataAndStopsTheLoadWithTheCount() = runBlocking {
        val dataStore = newDataStore()
        dataStore.edit { it[stringPreferencesKey("calendar_count")] = HijriCount.UmmAlQura.name }
        val message = assertFailsWith<IllegalStateException> { SettingsStore(dataStore).calendar.load() }.message.orEmpty()
        assertTrue("incomplete (1 of 3" in message, message)
    }

    @Test
    fun aNameThatNoLongerExistsStopsTheLoad() = runBlocking {
        val dataStore = newDataStore()
        dataStore.edit {
            it[stringPreferencesKey("calendar_count")] = "Observed"
            it[intPreferencesKey("calendar_adjustment_days")] = 0
            it[stringPreferencesKey("calendar_week_start")] = WeekStart.Monday.name
        }
        val message = assertFailsWith<IllegalArgumentException> { SettingsStore(dataStore).calendar.load() }.message.orEmpty()
        assertTrue("Observed" in message, message)
    }

    @Test
    fun anAdjustmentBeyondTwoDaysIsBrokenDataAndStopsTheLoad() = runBlocking {
        val dataStore = newDataStore()
        dataStore.edit {
            it[stringPreferencesKey("calendar_count")] = HijriCount.UmmAlQura.name
            it[intPreferencesKey("calendar_adjustment_days")] = 3
            it[stringPreferencesKey("calendar_week_start")] = WeekStart.Monday.name
        }
        val message = assertFailsWith<IllegalArgumentException> { SettingsStore(dataStore).calendar.load() }.message.orEmpty()
        assertTrue("at most 2 days" in message, message)
    }
}
