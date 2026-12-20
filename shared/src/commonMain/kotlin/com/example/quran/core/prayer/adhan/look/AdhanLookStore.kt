package com.example.quran.core.prayer.adhan.look

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.Atmosphere
import com.example.quran.core.scene.AtmospherePreferences
import com.example.quran.core.scene.encodeEffects
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import kotlinx.coroutines.flow.first

/**
 * The look of the adhan screen in the same small file as the other choices, under keys of its own. Nothing saved is a reader who never chose and gives [AdhanLook]'s defaults. The effects and the meaning
 * are saved together; the scene is saved whole or not at all (no own scene: the home's). A part of a block, or a name that no longer exists, is broken data and stops the load, like the other settings.
 */
class AdhanLookStore(private val dataStore: DataStore<Preferences>) {

    /**
     * Whether the reader has had a background for the adhan: false only before the first use, when the catalogue chooses Al-Aqsa at sunset, as the website does. Every save marks it, and
     * so did every choice of the old preset list, whose key this is; a scene of its own saved before the presets existed counts too.
     */
    internal suspend fun chosenBefore(): Boolean = dataStore.data.first().let { PLAYER in it || PICTURE in it }

    suspend fun display(): AdhanDisplay = dataStore.data.first().display()

    private fun Preferences.display() = AdhanDisplay(this[LOCKED] ?: false, this[OVER_APPS] ?: false)

    suspend fun load(): AdhanLook {
        val saved = dataStore.data.first()
        val words = WORDS_BLOCK.count { it in saved }
        val picture = picture(saved)
        if (words == 0) return AdhanLook(picture, display = saved.display())
        check(words == WORDS_BLOCK.size) { "The saved look of the adhan is incomplete ($words of ${WORDS_BLOCK.size} values of its effects and words)" }
        val effects = saved[EFFECTS]!!.split(SEPARATOR).filter { it.isNotEmpty() }.mapNotNull(AdhanEffect::savedOrNull).toSet()
        return AdhanLook(picture, effects, saved[MEANING]!!, saved.display())
    }

    /**
     * The adhan's own background. Until 2026-12-18 a website background or the plain sky was a preset saved under [PLAYER] beside the scene ("custom" when the scene was used), and
     * "Animate landscape" stilled the presets; such a choice is now the picture of that background, still where the presets were stilled.
     */
    private fun picture(saved: Preferences): AdhanPicture? {
        val scene = SCENE_BLOCK.count { it in saved }
        check(scene == 0 || scene == SCENE_BLOCK.size) { "The saved scene of the adhan is incomplete ($scene of ${SCENE_BLOCK.size} values)" }
        val own = if (scene == 0) null else ScenePicture.fromSavedName(saved[PICTURE]!!).let { chosen ->
            AdhanPicture(chosen, ScenePicture.savedLight(saved[LIGHT]!!), chosen.loaded(ScenePicture.savedMovement(saved[MOVEMENT]!!)), saved[MOVING]!!,
                effects = Atmosphere.saved(saved[ATMOSPHERE], saved[MOVEMENT]),
                tuning = TUNING.read(saved))
        }
        val preset = saved[PLAYER]
        if (preset == null || preset == CHOSEN || preset == OLD_CUSTOM) return own
        val picture = if (preset == OLD_PLAIN) ScenePicture.PlainSky
            else checkNotNull(ScenePicture.entries.firstOrNull { it.place?.pack == preset }) { "The adhan's saved background '$preset' is none of the website backgrounds in the app" }
        val chosen = AdhanPicture.of(picture)
        return if (saved[ANIMATE] == false) chosen.copy(movement = SceneMovement.None) else chosen
    }

    suspend fun save(look: AdhanLook) {
        dataStore.edit { saved ->
            saved[EFFECTS] = look.effects.sortedBy { it.ordinal }.joinToString(SEPARATOR) { it.name }
            saved[MEANING] = look.showMeaning
            saved[LOCKED] = look.display.locked
            saved[OVER_APPS] = look.display.overApps
            saved[PLAYER] = CHOSEN
            saved.remove(ANIMATE)
            val picture = look.picture
            if (picture == null) {
                TUNING.clear(saved)
                (SCENE_BLOCK + RETIRED_PLACE + ATMOSPHERE).forEach { saved.remove(it) }
            } else {
                saved[PICTURE] = picture.picture.name
                saved[LIGHT] = picture.light.name
                saved.remove(RETIRED_PLACE)
                saved[MOVEMENT] = picture.movement.name
                saved[MOVING] = picture.moving
                saved[ATMOSPHERE] = picture.effects.encodeEffects()
                TUNING.write(saved, picture.tuning)
            }
        }
    }

    private companion object {
        const val SEPARATOR = ","
        // The old presets' switch and selection (until 2026-12-18), read once by [picture]; a save removes the switch and marks the selection as [CHOSEN].
        val ANIMATE = booleanPreferencesKey("adhan_animate_presets")
        val LOCKED = booleanPreferencesKey("adhan_show_locked")
        val OVER_APPS = booleanPreferencesKey("adhan_show_over_apps")
        val PLAYER = stringPreferencesKey("adhan_player_background")
        const val CHOSEN = "scene"
        const val OLD_CUSTOM = "custom"
        const val OLD_PLAIN = "plain"
        val EFFECTS = stringPreferencesKey("adhan_effects")
        val MEANING = booleanPreferencesKey("adhan_meaning")
        val PICTURE = stringPreferencesKey("adhan_picture")
        val LIGHT = stringPreferencesKey("adhan_light")
        // Where the sun and the moon stood on a drawn sky, which left with the hand-drawn pictures (2026-12-18): read by no one, removed at the next save.
        val RETIRED_PLACE = stringPreferencesKey("adhan_body_place")
        val MOVEMENT = stringPreferencesKey("adhan_movement")
        val ATMOSPHERE = stringPreferencesKey("adhan_atmosphere")
        val TUNING = AtmospherePreferences("adhan")
        val MOVING = booleanPreferencesKey("adhan_moving")
        val WORDS_BLOCK = listOf(EFFECTS, MEANING)
        val SCENE_BLOCK = listOf(PICTURE, LIGHT, MOVEMENT, MOVING)
    }
}
