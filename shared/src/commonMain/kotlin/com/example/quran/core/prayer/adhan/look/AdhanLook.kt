package com.example.quran.core.prayer.adhan.look

import com.example.quran.core.scene.BodyPlace
import com.example.quran.core.scene.SceneLight
import com.example.quran.core.scene.SceneMovement
import com.example.quran.core.scene.ScenePicture
import com.example.quran.core.home.HomeSettings
import com.example.quran.core.scene.drawing.OurDrawing

/**
 * How the adhan screen looks, the reader's own choice (owner, 2026-12-03: "you could select between the backgrounds", and the effects chosen apart and combined): the drawn scene it stands on, the
 * effects of the call over it, and whether our meaning stands under the phrase. [picture] is null while the reader has not chosen one for the adhan: the screen then stands on the home's own scene, so a
 * new reader sees the world they already chose. The Arabic and the transliteration always show (owner: "the transliteration and the Arabic is very, very important"); the meaning is the one choice.
 */
data class AdhanLook(
    val picture: AdhanPicture? = null,
    val effects: Set<AdhanEffect> = setOf(AdhanEffect.LightsAnswer),
    val showMeaning: Boolean = true,
    val animatePresets: Boolean = true,
) {
    /**
     * The home's choices with the adhan's own scene in them, for the drawing and for the cards of the scenes, which read the home's choices. A drawn place we serve stands in the scene only
     * once its drawing is on the phone ([ready]); until then the adhan stands on the home's scene, so nothing waits (owner, 2026-12-03), and the reader's choice is kept for when it arrives.
     */
    fun sceneOf(home: HomeSettings, ready: Set<OurDrawing>): HomeSettings = picture?.takeIf { chosen -> chosen.picture.drawing.let { it == null || it in ready } }?.into(home) ?: home
}

/** A drawn scene of the home chosen for the adhan: the picture, its light, where the sun and the moon stand, what moves and whether it moves. A scene the picture cannot draw is refused, as on the home. */
data class AdhanPicture(val picture: ScenePicture, val light: SceneLight, val place: BodyPlace, val movement: SceneMovement, val moving: Boolean) {
    init {
        require(picture.offers(light) && picture.offers(movement)) { "The adhan's picture $picture cannot be drawn in the light $light with the movement $movement" }
    }

    fun into(home: HomeSettings): HomeSettings = home.copy(picture = picture, light = light, bodyPlace = place, movement = movement, moving = moving)

    companion object {
        /** The scene of [home]'s choices, taken for the adhan the moment the reader changes it there. */
        fun of(home: HomeSettings) = AdhanPicture(home.picture, home.light, home.bodyPlace, home.movement, home.moving)
    }
}
