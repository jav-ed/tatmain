package com.example.quran.core.prayer.adhan.look

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.scene.BodyPlace
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.settings.SettingsStore
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The look of the adhan screen: what is written comes back, going back to the home's picture forgets the adhan's own, and half a saved scene stops the load instead of drawing a guess. */
class AdhanLookStoreTest {
    private fun newDataStore(): DataStore<Preferences> {
        val file = File.createTempFile("adhan_look", ".preferences_pb").apply { delete(); deleteOnExit() }
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }

    private val own = AdhanLook(AdhanPicture(ScenePicture.Moon, SceneLight.Fixed, BodyPlace.InFront, SceneMovement.Rain, moving = false), effects = emptySet(), showMeaning = true)

    @Test
    fun olderPicturesUseTheSameReplacementsAsHome() = runBlocking {
        val data = newDataStore()
        val store = SettingsStore(data).adhanLook
        store.save(own)
        for ((name, replacement) in mapOf("Poster" to ScenePicture.Dunes, "Plant" to ScenePicture.Stillwater)) {
            data.edit { it[stringPreferencesKey("adhan_picture")] = name }
            assertEquals(own.copy(picture = checkNotNull(own.picture).copy(picture = replacement)), store.load())
        }
    }

    @Test
    fun aFirstLaunchHasTheDefaults() = runBlocking {
        assertEquals(AdhanLook(), SettingsStore(newDataStore()).adhanLook.load())
    }

    @Test
    fun anOwnSceneWithNoEffectComesBackFromAnotherStoreOnTheSameFile() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).adhanLook.save(own)
        assertEquals(own, SettingsStore(dataStore).adhanLook.load())
    }

    @Test
    fun sameAsTheHomeForgetsTheAdhansOwnScene() = runBlocking {
        val store = SettingsStore(newDataStore()).adhanLook
        store.save(own)
        store.save(own.copy(picture = null))
        assertEquals(own.copy(picture = null), store.load())
    }

    @Test
    fun changingPresetPreservesCustomSceneAndMotionPreference() = runBlocking {
        val data = newDataStore()
        val store = AdhanLookStore(data)
        store.save(own.copy(animatePresets = false))
        store.savePlayerBackground("background:fjord")
        assertEquals(own.copy(animatePresets = false), AdhanLookStore(data).load())
        store.save(own.copy(showMeaning = false))
        assertEquals("background:fjord", AdhanLookStore(data).playerBackground())
    }

    @Test
    fun halfASavedSceneStopsTheLoad() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).adhanLook.save(AdhanLook())
        dataStore.edit { it[stringPreferencesKey("adhan_picture")] = ScenePicture.Moon.name }
        assertFailsWith<IllegalStateException> { SettingsStore(dataStore).adhanLook.load() }
        Unit
    }
}
