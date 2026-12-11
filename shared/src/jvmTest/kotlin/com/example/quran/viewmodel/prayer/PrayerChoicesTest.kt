package com.example.quran.viewmodel.prayer

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.quran.core.personal.createJvmPersonalData
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.PrayerSettingsStore
import com.example.quran.core.prayer.model.CalculationMethod
import com.example.quran.core.prayer.model.Coordinates
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.core.prayer.place.PrayerPlace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Benefit 9/10: lost locations, mixed-place minutes and broken legacy migration cannot be checked by compilation. */
class PrayerChoicesTest {
    private val first = PrayerPlace("First fixture", null, Coordinates(24.0, 46.0), "Asia/Riyadh")
    private val second = PrayerPlace("Second fixture", null, Coordinates(52.0, 13.0), "Europe/Berlin")

    private fun store(scope: CoroutineScope): PrayerSettingsStore {
        val file = File.createTempFile("saved-places", ".preferences_pb").apply { delete(); deleteOnExit() }
        return PrayerSettingsStore(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }))
    }

    @Test
    fun legacyLocationAndMinutesMigrateOnceWithoutChangingTheSharedMethod() = runTest {
        val store = store(backgroundScope)
        val data = createJvmPersonalData()
        val old = PrayerSettings(place = first, method = CalculationMethod.Karachi, adjustments = PrayerAdjustments(dhuhr = 4))
        store.save(old)
        val choices = PrayerChoices(store, data.prayerPlaces, backgroundScope)
        choices.load()
        assertEquals(old.place, choices.state.value.place)
        assertEquals(old.adjustments, choices.state.value.adjustments)
        assertEquals(old.method, choices.state.value.method)
        val reloaded = PrayerChoices(store, data.prayerPlaces, backgroundScope)
        reloaded.load()
        assertEquals(choices.state.value, reloaded.state.value)
        assertEquals(1, data.prayerPlaces.all().size)
        assertFailsWith<IllegalStateException> { store.load() }
    }

    @Test
    fun rapidSelectionsKeepEachPlacesMinutesAndPickingTheSamePointDoesNotDuplicateIt() = runTest {
        val store = store(backgroundScope)
        val data = createJvmPersonalData()
        val choices = PrayerChoices(store, data.prayerPlaces, backgroundScope)
        choices.load()
        choices.add(first).join()
        val firstId = choices.state.value.savedPlaceId!!
        choices.update { it.copy(adjustments = PrayerAdjustments(fajr = 5)) }.join()
        choices.add(second).join()
        val secondId = choices.state.value.savedPlaceId!!
        assertEquals(0, choices.state.value.adjustments.fajr)
        val jobs = listOf(choices.select(firstId), choices.select(secondId), choices.select(firstId))
        jobs.forEach { it.join() }
        assertEquals(firstId, choices.state.value.savedPlaceId)
        assertEquals(5, choices.state.value.adjustments.fajr)
        choices.add(first).join()
        assertEquals(2, choices.places.value.size)
        assertEquals(5, choices.state.value.adjustments.fajr)
        assertEquals(choices.state.value, store.load(data.prayerPlaces))
    }

    @Test
    fun renamingKeepsTheSourceCityAndRemovalClearsTheActivePlaceWithoutChoosingAnother() = runTest {
        val store = store(backgroundScope)
        val data = createJvmPersonalData()
        val choices = PrayerChoices(store, data.prayerPlaces, backgroundScope)
        choices.load()
        choices.add(first).join()
        val id = choices.state.value.savedPlaceId!!
        choices.rename(id, "Home").join()
        assertEquals("Home", choices.places.value.single().label)
        assertEquals(first, choices.places.value.single().place)
        assertEquals(data.snapshot(), createJvmPersonalData().snapshot(), "Location records are outside personal exports")
        choices.remove(id).join()
        assertNull(choices.state.value.place)
        assertNull(store.load(data.prayerPlaces).savedPlaceId)
        assertTrue(choices.places.value.isEmpty())
    }
}
