package com.example.quran.core.prayer.adhan.look

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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

    private val own = AdhanLook(AdhanPicture(ScenePicture.Moon, SceneLight.Fixed, SceneMovement.Rain, moving = false), effects = emptySet(), showMeaning = true)

    @Test
    fun olderPicturesUseTheSameReplacementsAsHome() = runBlocking {
        val data = newDataStore()
        val store = SettingsStore(data).adhanLook
        store.save(own)
        for ((name, replacement) in mapOf("Poster" to ScenePicture.Dunes, "Plant" to ScenePicture.MountainLake)) {
            data.edit { it[stringPreferencesKey("adhan_picture")] = name }
            assertEquals(own.copy(picture = checkNotNull(own.picture).copy(picture = replacement)), store.load())
        }
    }

    @Test
    fun wakingTheScreenIsIndependentOfThePictureAndOffForExistingReaders() = runBlocking {
        val data = newDataStore()
        val store = SettingsStore(data).adhanLook
        store.save(own.copy(display = AdhanDisplay(locked = true)))
        assertEquals(own.picture, store.load().picture)
        store.save(store.load().copy(picture = null))
        assertEquals(AdhanDisplay(locked = true), store.display())
        data.edit { it.remove(booleanPreferencesKey("adhan_show_locked")) }
        assertEquals(AdhanDisplay(), store.load().display)
        assertEquals(AdhanDisplay(), store.display())
        store.save(own.copy(display = AdhanDisplay(overApps = true)))
        assertEquals(AdhanDisplay(overApps = true), store.display())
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

    // Until 2026-12-18 a website background was a preset saved beside the scene, and "Animate landscape" stilled the presets: such a choice loads as the picture of that background,
    // still where the presets were stilled; the plain sky is a picture too, and "custom" keeps the adhan's own scene. A save marks the adhan as chosen, so the first use never returns.
    @Test
    fun theOldPresetsLoadAsPicturesOfTheSameList() = runBlocking {
        suspend fun loaded(preset: String, animate: Boolean?): AdhanLook {
            val data = newDataStore()
            AdhanLookStore(data).save(own)
            data.edit {
                it[stringPreferencesKey("adhan_player_background")] = preset
                if (animate != null) it[booleanPreferencesKey("adhan_animate_presets")] = animate
            }
            return AdhanLookStore(data).load()
        }
        assertEquals(AdhanPicture(ScenePicture.Fjord, SceneLight.SunAndMoon, SceneMovement.None, moving = true), loaded("background:fjord", animate = false).picture)
        assertEquals(AdhanPicture.of(ScenePicture.AqsaBlue), loaded("background:aqsa-blue", animate = null).picture)
        assertEquals(AdhanPicture.of(ScenePicture.PlainSky), loaded("plain", animate = true).picture)
        assertEquals(own, loaded("custom", animate = true))
        assertFailsWith<IllegalStateException> { loaded("background:nowhere", animate = null) }
        val fresh = AdhanLookStore(newDataStore())
        assertEquals(false, fresh.chosenBefore())
        fresh.save(AdhanLook())
        assertEquals(true, fresh.chosenBefore())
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
