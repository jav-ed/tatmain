package com.example.quran.core.scene

import com.example.quran.core.language.words.LookAtmosphereText
import com.example.quran.core.language.words.SharedStatesText

/**
 * What moves in the picture of a scene, whatever the hour is (Project_Manag/Docs/Design/Home/backdrop_Layers.md): the independent atmosphere is layered over the motion of the
 * painting's shader ([ScenePicture.offers]); the leaves, snow, fireflies and clouds drawn over a picture went with the hand-drawn pictures (owner, 2026-12-18). The reader can also let
 * the movement stand still ([com.example.quran.core.home.HomeSettings.moving]), and a phone that asks for less motion always does.
 */
enum class SceneMovement(private val labelWords: () -> String, private val lineWords: () -> String) {
    None({ SharedStatesText.none }, { LookAtmosphereText.standsStill }),
    // Saved as Rain since the original paintings. Each scene defines its own weather.
    Rain({ LookAtmosphereText.rain }, { LookAtmosphereText.ownWeather }),
    Breeze({ LookAtmosphereText.breeze }, { LookAtmosphereText.breezeLine });

    val label: String get() = labelWords()
    val line: String get() = lineWords()
}
