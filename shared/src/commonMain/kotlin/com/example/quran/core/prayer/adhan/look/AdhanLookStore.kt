package com.example.quran.core.prayer.adhan.look

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.quran.core.scene.BodyPlace
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import kotlinx.coroutines.flow.first

/**
 * The look of the adhan screen in the same small file as the other choices, under keys of its own. Nothing saved is a reader who never chose and gives [AdhanLook]'s defaults. The effects and the meaning
 * are saved together; the scene is saved whole or not at all (no own scene: the home's). A part of a block, or a name that no longer exists, is broken data and stops the load, like the other settings.
 */
class AdhanLookStore(private val dataStore: DataStore<Preferences>) {

    // Both players and the editor share one selection. Keep the custom scene intact when trying a preset.
    internal suspend fun playerBackground(): String? = dataStore.data.first()[PLAYER]

    internal suspend fun savePlayerBackground(id: String) {
        dataStore.edit { it[PLAYER] = id }
    }

    suspend fun load(): AdhanLook {
        val saved = dataStore.data.first()
        val words = WORDS_BLOCK.count { it in saved }
        if (words == 0) return AdhanLook()
        check(words == WORDS_BLOCK.size) { "The saved look of the adhan is incomplete ($words of ${WORDS_BLOCK.size} values of its effects and words)" }
        val scene = SCENE_BLOCK.count { it in saved }
        check(scene == 0 || scene == SCENE_BLOCK.size) { "The saved scene of the adhan is incomplete ($scene of ${SCENE_BLOCK.size} values)" }
        val effects = saved[EFFECTS]!!.split(SEPARATOR).filter { it.isNotEmpty() }.map(AdhanEffect::valueOf).toSet()
        val picture = if (scene == 0) null else ScenePicture.fromSavedName(saved[PICTURE]!!).let { chosen ->
            AdhanPicture(chosen, ScenePicture.savedLight(chosen, SceneLight.valueOf(saved[LIGHT]!!)), BodyPlace.valueOf(saved[PLACE]!!),
                ScenePicture.savedMovement(chosen, SceneMovement.valueOf(saved[MOVEMENT]!!)), saved[MOVING]!!)
        }
        return AdhanLook(picture, effects, saved[MEANING]!!, saved[ANIMATE] ?: true)
    }

    suspend fun save(look: AdhanLook) {
        dataStore.edit { saved ->
            saved[EFFECTS] = look.effects.sortedBy { it.ordinal }.joinToString(SEPARATOR) { it.name }
            saved[MEANING] = look.showMeaning
            saved[ANIMATE] = look.animatePresets
            val picture = look.picture
            if (picture == null) {
                SCENE_BLOCK.forEach { saved.remove(it) }
            } else {
                saved[PICTURE] = picture.picture.name
                saved[LIGHT] = picture.light.name
                saved[PLACE] = picture.place.name
                saved[MOVEMENT] = picture.movement.name
                saved[MOVING] = picture.moving
            }
        }
    }

    private companion object {
        const val SEPARATOR = ","
        val ANIMATE = booleanPreferencesKey("adhan_animate_presets")
        val PLAYER = stringPreferencesKey("adhan_player_background")
        val EFFECTS = stringPreferencesKey("adhan_effects")
        val MEANING = booleanPreferencesKey("adhan_meaning")
        val PICTURE = stringPreferencesKey("adhan_picture")
        val LIGHT = stringPreferencesKey("adhan_light")
        val PLACE = stringPreferencesKey("adhan_body_place")
        val MOVEMENT = stringPreferencesKey("adhan_movement")
        val MOVING = booleanPreferencesKey("adhan_moving")
        val WORDS_BLOCK = listOf(EFFECTS, MEANING)
        val SCENE_BLOCK = listOf(PICTURE, LIGHT, PLACE, MOVEMENT, MOVING)
    }
}
