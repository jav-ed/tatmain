package com.example.quran.core.scene

/** The three choices that draw a scene (the home, the adhan screen): the picture, its light and what moves. */
data class Scene(val picture: ScenePicture, val light: SceneLight, val movement: SceneMovement, val tuning: AtmosphereSettings = AtmosphereSettings(),
    val effects: Set<Atmosphere> = emptySet(),
) {
    init {
        picture.checkEffects(effects, movement)
        require(picture.offers(movement)) { "The picture $picture cannot show the movement $movement" }
    }

    val moves get() = movement != SceneMovement.None || effects.isNotEmpty()

    /** The same scene without its movement: what a scene draws for a reader who lets nothing move, and what a phone that asks for less motion gets. */
    fun still(): Scene = copy(movement = SceneMovement.None, effects = emptySet())
}

/**
 * The starting choice of the home and what it shows while a chosen picture is not on the phone: Ebru, the one painting inside the app, in its breeze (owner, 2026-12-18, when the
 * hand-drawn lake left). It was the first of the finished looks, which were folded into the pictures the same day: a picture is chosen with its own movement ([ScenePicture.ownMovement]).
 */
val STARTING_SCENE = Scene(ScenePicture.Ebru, SceneLight.SunAndMoon, ScenePicture.Ebru.ownMovement)
