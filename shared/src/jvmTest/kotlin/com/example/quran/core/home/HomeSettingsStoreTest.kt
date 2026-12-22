package com.example.quran.core.home

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.settings.SettingsStore
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The choices of the home: what is written comes back, nothing saved gives the defaults, broken data stops the load with a message that says what. */
class HomeSettingsStoreTest {
    private fun newDataStore(): DataStore<Preferences> {
        val file = File.createTempFile("home", ".preferences_pb").apply { delete(); deleteOnExit() }
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }

    private val chosen = HomeSettings(
        picture = ScenePicture.Moon, up = HomeContent.Yours, right = HomeContent.Nothing, left = HomeContent.Prayer, down = HomeContent.AllFeatures,
        showPrayerLine = false, showArrows = true, hintSeen = true, light = SceneLight.Fixed, movement = SceneMovement.Rain, moving = false,
        doubleTapReads = false,
    )

    @Test
    fun aFirstLaunchHasTheDefaults() = runBlocking {
        assertEquals(HomeSettings(), SettingsStore(newDataStore()).home.load())
    }

    @Test
    fun whatIsSavedComesBackUnchangedFromAnotherStoreOnTheSameFile() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).home.save(chosen)
        assertEquals(chosen, SettingsStore(dataStore).home.load())
    }

    @Test
    fun retiredScenesKeepTheOtherChoicesAndOldStillPicturesStayStill() = runBlocking {
        val data = newDataStore()
        val store = SettingsStore(data).home
        for ((old, picture) in mapOf("Poster" to ScenePicture.Dunes, "Plant" to ScenePicture.MountainLake)) {
            val expected = HomeSettings(picture = picture, movement = com.example.quran.core.scene.SceneMovement.None, moving = false)
            store.save(expected)
            data.edit {
                it[stringPreferencesKey("home_picture")] = old
                it.remove(stringPreferencesKey("home_movement"))
            }
            assertEquals(expected, store.load())
        }
    }

    @Test
    fun everyPictureThatIsOfferedComesBackFromTheFile() = runBlocking {
        val store = SettingsStore(newDataStore()).home
        ScenePicture.entries.forEach { picture ->
            store.save(HomeSettings(picture = picture))
            assertEquals(picture, store.load().picture)
        }
    }

    @Test
    fun everyContentThatCanBeChosenComesBackFromTheFile() = runBlocking {
        val store = SettingsStore(newDataStore()).home
        HomeContent.entries.forEach { content ->
            store.save(HomeSettings().assign(FingerDirection.Up, content))
            assertEquals(content, store.load().up)
        }
    }

    @Test
    fun theLastSaveWins() = runBlocking {
        val store = SettingsStore(newDataStore()).home
        store.save(chosen)
        store.save(chosen.assign(FingerDirection.Right, HomeContent.Calendar))
        assertEquals(HomeContent.Calendar, store.load().right)
        assertEquals(HomeContent.Prayer, store.load().left, "the swap was kept whole")
    }

    @Test
    fun aPartOfTheBlockIsBrokenDataAndStopsTheLoadWithTheCount() = runBlocking {
        val dataStore = newDataStore()
        dataStore.edit { it[stringPreferencesKey("home_picture")] = ScenePicture.Dunes.name }
        val message = assertFailsWith<IllegalStateException> { SettingsStore(dataStore).home.load() }.message.orEmpty()
        assertTrue("incomplete (1 of 7" in message, message)
    }

    // The block an older version wrote has the first values only (the arrows' old switch among them), and its picture may be the Photograph, which the app no longer has (Project_Manag/Docs/Design/Home/backdrop_Layers.md,
    // "Choices that were saved before"). It loads whole: the dunes for the photograph, the defaults for the light, the place of the sun and the arrows (the old switch was on by
    // default, so it is not read), everything else as it was saved.
    @Test
    fun aBlockFromBeforeTheLightKeepsItsChoicesAndAPhotographBecomesTheDunes() = runBlocking {
        val dataStore = newDataStore()
        dataStore.edit {
            it[stringPreferencesKey("home_picture")] = "Photograph"
            it[stringPreferencesKey("home_up")] = HomeContent.Yours.name
            it[stringPreferencesKey("home_right")] = HomeContent.Quran.name
            it[stringPreferencesKey("home_left")] = HomeContent.Calendar.name
            it[stringPreferencesKey("home_down")] = HomeContent.AllFeatures.name
            it[booleanPreferencesKey("home_prayer_line")] = false
            it[booleanPreferencesKey("home_arrows")] = true
            it[booleanPreferencesKey("home_hint_seen")] = true
        }
        val expected = HomeSettings(
            picture = ScenePicture.Dunes, up = HomeContent.Yours, right = HomeContent.Quran, left = HomeContent.Calendar, down = HomeContent.AllFeatures,
            showPrayerLine = false, showArrows = false, hintSeen = true,
        )
        assertEquals(expected, SettingsStore(dataStore).home.load())
    }

    // A picture that cannot show the movement saved with it is a block that contradicts itself, and the load stops with the names (the page never writes one: it uses withPicture).
    @Test
    fun aMovementThatThePictureCannotShowStopsTheLoad() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).home.save(chosen)
        dataStore.edit {
            it[stringPreferencesKey("home_picture")] = ScenePicture.Ebru.name
            it[stringPreferencesKey("home_movement")] = SceneMovement.Rain.name
        }
        val message = assertFailsWith<IllegalArgumentException> { SettingsStore(dataStore).home.load() }.message.orEmpty()
        assertTrue("Ebru" in message && "Rain" in message, message)
    }

    // The pictures taken out when the paintings came become the painted lake, and the lights and movements only the drawn pictures had become the nearest the paintings draw: a sky
    // that turned is the sun and the moon, a falling or floating movement none (owner, 2026-12-17 and 2026-12-18).
    @Test
    fun removedPicturesBecomeTheLakeAndRepaintedOnesDropWhatTheyCannotShow() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).home.save(chosen)
        dataStore.edit {
            it[stringPreferencesKey("home_picture")] = "Tree"
            it[stringPreferencesKey("home_light")] = "TurningSky"
            it[stringPreferencesKey("home_movement")] = "Fireflies"
        }
        val tree = SettingsStore(dataStore).home.load()
        assertEquals(Triple(ScenePicture.MountainLake, SceneLight.SunAndMoon, SceneMovement.None), Triple(tree.picture, tree.light, tree.movement))
        dataStore.edit {
            it[stringPreferencesKey("home_picture")] = ScenePicture.Dunes.name
            it[stringPreferencesKey("home_movement")] = "Clouds"
        }
        val dunes = SettingsStore(dataStore).home.load()
        assertEquals(Triple(ScenePicture.Dunes, SceneLight.SunAndMoon, SceneMovement.None), Triple(dunes.picture, dunes.light, dunes.movement))
    }

    @Test
    fun aPictureThatNoLongerExistsStopsTheLoad() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).home.save(chosen)
        dataStore.edit { it[stringPreferencesKey("home_picture")] = "Aurora" }
        val message = assertFailsWith<IllegalArgumentException> { SettingsStore(dataStore).home.load() }.message.orEmpty()
        assertTrue("Aurora" in message, message)
    }

    @Test
    fun twoSlidesThatBringTheSameOverviewAreBrokenDataAndStopTheLoad() = runBlocking {
        val dataStore = newDataStore()
        SettingsStore(dataStore).home.save(chosen)
        dataStore.edit { it[stringPreferencesKey("home_up")] = HomeContent.Prayer.name }
        val message = assertFailsWith<IllegalArgumentException> { SettingsStore(dataStore).home.load() }.message.orEmpty()
        assertTrue("Prayer" in message, message)
    }
}
