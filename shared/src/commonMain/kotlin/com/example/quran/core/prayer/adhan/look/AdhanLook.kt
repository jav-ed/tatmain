package com.example.quran.core.prayer.adhan.look

import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.Atmosphere
import com.example.quran.core.scene.AtmosphereSettings
import com.example.quran.core.scene.checkEffects
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.scene.ReadyPlaces

/**
 * How the adhan screen looks, the reader's own choice (owner, 2026-12-03: "you could select between the backgrounds", and the effects chosen apart and combined): the background it stands on, from
 * the same list as the home's (owner, 2026-12-18), the
 * effects of the call over it, and whether our meaning stands under the phrase. [picture] is null while the reader has not chosen one for the adhan: the screen then stands on the home's own scene, so a
 * new reader sees the world they already chose. The Arabic and the transliteration always show (owner: "the transliteration and the Arabic is very, very important"); the meaning is the one choice.
 */
data class AdhanLook(
    val picture: AdhanPicture? = null,
    val effects: Set<AdhanEffect> = emptySet(),
    val showMeaning: Boolean = true,
    val display: AdhanDisplay = AdhanDisplay(),
) {
    /**
     * The home's choices with the adhan's own scene in them, for the drawing and for the cards of the scenes, which read the home's choices. A painting we serve stands in the scene only
     * once it is on the phone ([ready]); until then the adhan stands on the home's scene, so nothing waits (owner, 2026-12-03), and the reader's choice is kept for when it arrives.
     */
    fun sceneOf(home: HomeSettings, ready: ReadyPlaces): HomeSettings = picture?.takeIf { ready.has(it.picture) }?.into(home) ?: home
}

/** A scene of the home chosen for the adhan: the picture, its light, what moves and whether it moves. A scene the picture cannot draw is refused, as on the home. */
data class AdhanPicture(val picture: ScenePicture, val light: SceneLight, val movement: SceneMovement, val moving: Boolean, val tuning: AtmosphereSettings = AtmosphereSettings(),
    val effects: Set<Atmosphere> = emptySet(),
) {
    init {
        picture.checkEffects(effects, movement)
        require(picture.offers(movement)) { "The adhan's picture $picture cannot show the movement $movement" }
    }

    fun into(home: HomeSettings): HomeSettings = home.copy(picture = picture, light = light, movement = movement, moving = moving, tuning = tuning, effects = effects)

    companion object {
        /** The scene of [home]'s choices, taken for the adhan the moment the reader changes it there. */
        fun of(home: HomeSettings) = AdhanPicture(home.picture, home.light, home.movement, home.moving, home.tuning, home.effects)

        /** [picture] chosen for the adhan, with its own movement, as on the home. */
        fun of(picture: ScenePicture) = AdhanPicture(picture, SceneLight.SunAndMoon, picture.ownMovement, moving = true)
    }
}
