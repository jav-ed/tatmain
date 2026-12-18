package com.example.quran.core.scene

import com.example.quran.core.scene.ScenePicture.*

/** One order for the compact strip, the gallery and the voice player, even before a download. */
internal enum class BackgroundGroup(val title: String, vararg entries: ScenePicture) {
    Sacred("Sacred places", Makkah, Madinah, AqsaSunset, AqsaBlue),
    Gardens("Gardens & courtyards", Andalusia, SunlitCourtyard, OliveTree, Oasis, Java),
    Land("Land & water", MountainLake, Coast, Grotto, Fjord, Dunes),
    Skies("Skies & weather", Moon, DistantStorm, RainOnGlass, Sahel, Dusk),
    Simple("Simple", Ebru, Lattice, PlainSky, Quiet);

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
