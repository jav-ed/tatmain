package com.example.quran.core.scene

import com.example.quran.core.language.words.LookAtmosphereText

/** Each effect has its own switch. The scene's authored weather stays a separate choice. */
enum class Atmosphere(private val labelWords: () -> String) {
    Rain({ LookAtmosphereText.rain }), Snow({ LookAtmosphereText.snow }), Fireflies({ LookAtmosphereText.fireflies }), Leaves({ LookAtmosphereText.leavesAndPetals });

    val label: String get() = labelWords()

    fun availableOn(picture: ScenePicture): Boolean {
        if (!hasAtmosphereShader || picture == ScenePicture.Ebru || picture == ScenePicture.Quiet || picture == ScenePicture.PlainSky) return false
        // These pictures already draw their own showers or insects even in their ordinary animation.
        return when (this) {
            Rain -> picture != ScenePicture.Makkah && picture != ScenePicture.RainOnGlass
            Fireflies -> picture != ScenePicture.Java && picture != ScenePicture.Sahel
            Snow, Leaves -> true
        }
    }

    companion object {
        internal fun saved(value: String?, movement: String?): Set<Atmosphere> {
            // The first adjustable rain was a single movement, always over a breeze.
            if (movement == "Rainfall") {
                check(value == null) { "A saved scene contains both legacy Rainfall and separate effects: '$value'" }
                return setOf(Rain)
            }
            if (value.isNullOrEmpty()) return emptySet()
            val effects = value.split(',').map(::valueOf)
            check(effects.toSet().size == effects.size) { "Duplicate saved atmosphere in '$value'" }
            return effects.toSet()
        }
    }
}

internal fun Set<Atmosphere>.encodeEffects() = sortedBy { it.ordinal }.joinToString(",") { it.name }

// Some paintings use the weather setting for mist, dust, light or ripples alone.
internal val ScenePicture.weatherHasRain: Boolean
    get() = when (this) {
        ScenePicture.Grotto, ScenePicture.Dunes, ScenePicture.Lattice, ScenePicture.Moon -> false
        else -> offers(SceneMovement.Rain)
    }

internal fun ScenePicture.checkEffects(effects: Set<Atmosphere>, movement: SceneMovement) {
    require(effects.all { it.availableOn(this) }) { "The background $this does not support all of $effects" }
    require(!weatherHasRain || movement != SceneMovement.Rain || Atmosphere.Rain !in effects) {
        "The background $this cannot combine its own weather with an extra shower"
    }
}
