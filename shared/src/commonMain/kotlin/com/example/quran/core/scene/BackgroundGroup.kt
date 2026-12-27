package com.example.quran.core.scene

import com.example.quran.core.language.words.LookScenesText

import com.example.quran.core.scene.ScenePicture.*

/** One order for the compact strip, the gallery and the voice player, even before a download. */
internal enum class BackgroundGroup(private val titleWords: () -> String, vararg entries: ScenePicture) {
    Sacred({ LookScenesText.sacredPlaces }, Makkah, Madinah, AqsaSunset, AqsaBlue),
    Gardens({ LookScenesText.gardens }, Andalusia, SunlitCourtyard, OliveTree, Oasis, Java),
    Land({ LookScenesText.landAndWater }, MountainLake, Coast, Grotto, Fjord, Dunes),
    Skies({ LookScenesText.skies }, Moon, DistantStorm, RainOnGlass, Sahel, Dusk),
    Simple({ LookScenesText.simple }, Ebru, Lattice, PlainSky, Quiet);

    val title: String get() = titleWords()
    val pictures = entries.toList()

    companion object {
        init {
            val assigned = entries.flatMap { it.pictures }
            val misplaced = ScenePicture.entries.filter { picture -> assigned.count { it == picture } != 1 }
            check(misplaced.isEmpty()) { "Every background needs exactly one gallery group. Check $misplaced" }
        }
        fun of(picture: ScenePicture) = entries.single { picture in it.pictures }
    }
}
