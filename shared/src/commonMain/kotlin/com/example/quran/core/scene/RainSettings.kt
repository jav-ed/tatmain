package com.example.quran.core.scene

/** Percentages, with signed wind so the same shower can cross either way. */
data class RainSettings(val amount: Int, val wind: Int, val size: Int, val speed: Int) {
    init {
        require(amount in 1..100 && wind in -100..100 && size in 1..100 && speed in 1..100) {
            "Rain needs amount, drop size and speed in 1..100 and wind in -100..100, got amount=$amount wind=$wind size=$size speed=$speed"
        }
    }

    internal fun encode() = "$amount,$wind,$size,$speed"

    companion object {
        val Drizzle = RainSettings(32, -12, 21, 32)
        val Steady = RainSettings(58, 24, 50, 56)
        val Downpour = RainSettings(94, 55, 85, 84)

        internal fun decode(value: String): RainSettings {
            val parts = value.split(',')
            require(parts.size == 4) { "Saved rain needs amount, wind, size and speed, got '$value'" }
            val (amount, wind, size, speed) = parts.map {
                requireNotNull(it.toIntOrNull()) { "Invalid number '$it' in saved rain '$value'" }
            }
            return RainSettings(amount, wind, size, speed)
        }
    }
}

// Only Android has the GL pass. Other targets keep their existing motion choices.
internal expect val hasAtmosphereShader: Boolean
