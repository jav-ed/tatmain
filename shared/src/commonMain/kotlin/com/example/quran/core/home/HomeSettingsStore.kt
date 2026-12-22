package com.example.quran.core.home

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.design.gestures.FingerDirection
import kotlinx.coroutines.flow.first
import com.example.quran.core.scene.Atmosphere
import com.example.quran.core.scene.AtmospherePreferences
import com.example.quran.core.scene.encodeEffects
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture

/**
 * The choices of the home (the starting picture and its light, what each slide brings, the line and the arrows, the hint seen) in the same small file as the other choices, under keys
 * of their own. Nothing saved is the first launch and gives the defaults of [HomeSettings]. Once anything is saved the whole first block is there: a part of it, a name that no longer
 * exists or two slides that bring the same overview is broken data and stops the load, like the other settings. Two things are allowed, both named here and nowhere else (the upgrades
 * of a store that has no version): the choices that came after the first block ([LIGHT], [MOVEMENT], [MOVING], [ARROWS_ALWAYS], [DOUBLE_TAP]) may be missing from a block saved before them and then keep their defaults, and a
 * picture, light or movement that was taken out of the app is replaced by the one named in [ScenePicture.fromSavedName], [ScenePicture.savedLight] and [ScenePicture.savedMovement].
 */
class HomeSettingsStore(private val dataStore: DataStore<Preferences>) {

    suspend fun load(): HomeSettings {
        val saved = dataStore.data.first()
        val present = FIRST_BLOCK.count { it in saved }
        if (present == 0) return HomeSettings()
        check(present == FIRST_BLOCK.size) { "The saved choices of the home are incomplete ($present of ${FIRST_BLOCK.size} values)" }
        val standard = HomeSettings()
        val picture = ScenePicture.fromSavedName(saved[PICTURE]!!)
        return HomeSettings(
            picture = picture,
            up = HomeContent.valueOf(saved[UP]!!),
            right = HomeContent.valueOf(saved[RIGHT]!!),
            left = HomeContent.valueOf(saved[LEFT]!!),
            down = HomeContent.valueOf(saved[DOWN]!!),
            showPrayerLine = saved[PRAYER_LINE]!!,
            showArrows = saved[ARROWS_ALWAYS] ?: standard.showArrows,
            hintSeen = saved[HINT_SEEN]!!,
            doubleTapReads = saved[DOUBLE_TAP] ?: standard.doubleTapReads,
            light = saved[LIGHT]?.let(ScenePicture::savedLight) ?: standard.light,
            movement = saved[MOVEMENT]?.let { picture.loaded(ScenePicture.savedMovement(it)) } ?: SceneMovement.None,
            effects = Atmosphere.saved(saved[ATMOSPHERE], saved[MOVEMENT]),
            tuning = TUNING.read(saved),
            moving = saved[MOVING] ?: standard.moving,
        )
    }

    suspend fun save(settings: HomeSettings) {
        dataStore.edit { saved ->
            saved[PICTURE] = settings.picture.name
            saved[UP] = settings.contentOf(FingerDirection.Up).name
            saved[RIGHT] = settings.contentOf(FingerDirection.Right).name
            saved[LEFT] = settings.contentOf(FingerDirection.Left).name
            saved[DOWN] = settings.contentOf(FingerDirection.Down).name
            saved[PRAYER_LINE] = settings.showPrayerLine
            saved[ARROWS_ALWAYS] = settings.showArrows
            saved.remove(RETIRED_ARROWS)
            saved[HINT_SEEN] = settings.hintSeen
            saved[DOUBLE_TAP] = settings.doubleTapReads
            saved[LIGHT] = settings.light.name
            saved.remove(RETIRED_PLACE)
            saved[MOVEMENT] = settings.movement.name
            saved[MOVING] = settings.moving
            saved[ATMOSPHERE] = settings.effects.encodeEffects()
            TUNING.write(saved, settings.tuning)
        }
    }

    private companion object {
        val PICTURE = stringPreferencesKey("home_picture")
        val UP = stringPreferencesKey("home_up")
        val RIGHT = stringPreferencesKey("home_right")
        val LEFT = stringPreferencesKey("home_left")
        val DOWN = stringPreferencesKey("home_down")
        val PRAYER_LINE = booleanPreferencesKey("home_prayer_line")
        val DOUBLE_TAP = booleanPreferencesKey("home_double_tap_reads")
        // The arrows stood at the edges all the time and the switch was on for everyone who had saved anything. Since 2026-12-11 they show only while the home is learned unless the reader keeps
        // them, so the old value says nothing about that wish: it is not read, and every reader starts from the new default once.
        val RETIRED_ARROWS = booleanPreferencesKey("home_arrows")
        val ARROWS_ALWAYS = booleanPreferencesKey("home_arrows_always")
        val HINT_SEEN = booleanPreferencesKey("home_hint_seen")
        val LIGHT = stringPreferencesKey("home_light")
        // Where the sun and the moon stood on a drawn sky, which left with the hand-drawn pictures (2026-12-18): read by no one, removed at the next save.
        val RETIRED_PLACE = stringPreferencesKey("home_body_place")
        val MOVEMENT = stringPreferencesKey("home_movement")
        val ATMOSPHERE = stringPreferencesKey("home_atmosphere")
        val TUNING = AtmospherePreferences("home")
        val MOVING = booleanPreferencesKey("home_moving")
        val FIRST_BLOCK = listOf(PICTURE, UP, RIGHT, LEFT, DOWN, PRAYER_LINE, HINT_SEEN)
    }
}
