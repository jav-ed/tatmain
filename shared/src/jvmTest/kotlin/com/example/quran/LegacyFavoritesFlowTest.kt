package com.example.quran

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.settings.SettingsStore
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** Saved places that an older version kept in the settings file move to the database once, and the file is cleared after the database has them (P1). */
@OptIn(ExperimentalTestApi::class)
class LegacyFavoritesFlowTest : FlowTest() {
    @Test
    fun savedPlacesOfTheSettingsFileAreMovedToTheDatabaseAndTakenOutOfTheFile() {
        val file = File.createTempFile("legacy", ".preferences_pb").apply { delete(); deleteOnExit() }
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        runBlocking { dataStore.edit { it[stringSetPreferencesKey("favorites")] = setOf("2:34", "18:10", "2:5-9") } }
        val store = SettingsStore(dataStore)
        runBlocking { store.saveWelcomed() }
        // A place the database holds already stays, the old places are added to it.
        runBlocking { personalData.replaceSavedPassages(setOf(SavedPassage(AyahRef(1, 1)))) }

        runApp(store) {
            waitUntil(timeoutMillis = FLOW_TIMEOUT_MILLIS) { runBlocking { store.load() }.legacyFavorites.isEmpty() }
            assertEquals(
                setOf(SavedPassage(AyahRef(1, 1)), SavedPassage(AyahRef(2, 34)), SavedPassage(AyahRef(18, 10)), SavedPassage(AyahRef(2, 5), AyahRef(2, 9))),
                runBlocking { personalData.savedPassages() },
            )
        }
    }
}
