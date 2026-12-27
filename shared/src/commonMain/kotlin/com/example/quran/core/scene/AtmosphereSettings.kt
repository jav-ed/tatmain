package com.example.quran.core.scene

import com.example.quran.core.language.words.LookAtmosphereText

/** Tuning is independent of the switches, including when all effects are off. */
data class AtmosphereSettings(
    val rain: RainSettings = RainSettings.Steady,
    val snow: SnowSettings = SnowSettings.Steady,
    val fireflies: FireflySettings = FireflySettings.Glowing,
    val falling: FallingKind = FallingKind.Leaves,
    val leaves: LeafSettings = LeafSettings(),
    val petals: PetalSettings = PetalSettings(),
)

data class SnowSettings(val amount: Int, val size: Int, val wind: Int, val speed: Int) {
    init {
        require(amount in 1..100 && size in 1..100 && wind in -100..100 && speed in 1..100) {
            "Snow needs amount, flake size and speed in 1..100 and wind in -100..100, got amount=$amount size=$size wind=$wind speed=$speed"
        }
    }

    companion object {
        val Gentle = SnowSettings(25, 34, -6, 24)
        val Steady = SnowSettings(55, 50, 15, 50)
        val Blizzard = SnowSettings(96, 68, 78, 89)
    }
}

data class FireflySettings(val amount: Int, val glow: Int, val movement: Int, val pulse: Int) {
    init {
        require(amount in 1..100 && glow in 1..100 && movement in 1..100 && pulse in 1..100) {
            "Firefly controls need percentages in 1..100, got amount=$amount glow=$glow movement=$movement pulse=$pulse"
        }
    }

    companion object {
        val Subtle = FireflySettings(28, 35, 29, 22)
        val Glowing = FireflySettings(50, 60, 50, 50)
        val Enchanted = FireflySettings(87, 94, 66, 74)
    }
}

// The single stored switch remains "Leaves" so existing installations keep their choice.
enum class FallingKind(private val labelWords: () -> String) {
    Leaves({ LookAtmosphereText.leaves }), Petals({ LookAtmosphereText.petals });

    val label: String get() = labelWords()
}

enum class LeafPalette(private val labelWords: () -> String) {
    Spring({ LookAtmosphereText.spring }), Autumn({ LookAtmosphereText.autumn }), Golden({ LookAtmosphereText.golden });

    val label: String get() = labelWords()
}

/** A palette changes only the colours, keeping the reader's wind and pace. */
data class LeafSettings(
    val palette: LeafPalette = LeafPalette.Golden,
    val amount: Int = 38,
    val size: Int = 50,
    val wind: Int = 18,
    val speed: Int = 43,
) {
    init {
        require(amount in 1..100 && size in 1..100 && wind in -100..100 && speed in 1..100) {
            "Leaves need amount, size and speed in 1..100 and wind in -100..100, got amount=$amount size=$size wind=$wind speed=$speed"
        }
    }
}

enum class PetalPalette(private val labelWords: () -> String) {
    Blush({ LookAtmosphereText.blush }), Ivory({ LookAtmosphereText.ivory }), Rose({ LookAtmosphereText.rose });

    val label: String get() = labelWords()
}

data class PetalSettings(
    val palette: PetalPalette = PetalPalette.Blush,
    val amount: Int = 48,
    val size: Int = 55,
    val wind: Int = 12,
    val speed: Int = 40,
) {
    init {
        require(amount in 1..100 && size in 1..100 && wind in -100..100 && speed in 1..100) {
            "Petals need amount, size and speed in 1..100 and wind in -100..100, got amount=$amount size=$size wind=$wind speed=$speed"
        }
    }
}
