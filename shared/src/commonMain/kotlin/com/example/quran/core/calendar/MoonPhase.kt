package com.example.quran.core.calendar

import kotlin.math.PI
import kotlin.math.cos

/** How much of the moon's face is lit at a moment, from 0 (new) to 1 (full), and whether it is growing. */
data class MoonShape(val lit: Float, val waxing: Boolean) {
    init {
        require(lit in 0f..1f) { "The lit share of the moon is from 0 to 1, $lit was given" }
    }
}

/**
 * The phase of the moon for the picture on the home. It is the *mean* moon (an even 29.53 days from a known new moon), which is a few hours away from the real one at most
 * and is good for a drawing. It is not a sighting and it is not the Hijri day: the calendar of the app counts by its own rules (Project_Manag/Docs/Calendar/calculations.md),
 * and a thin crescent in the picture on the first of a month must never be taken for a claim that the new moon was seen.
 */
object MoonPhase {
    const val SYNODIC_DAYS = 29.530588853

    // The new moon of 2000-01-06 at 18:14 UTC, the usual reference of the mean moon, in whole seconds since 1970.
    private const val REFERENCE_NEW_MOON_UTC_SECONDS = 947_182_440L
    private const val SECONDS_PER_DAY = 86_400.0

    /** Days since the last new moon, from 0 up to but not including [SYNODIC_DAYS]. */
    fun ageDays(utcSeconds: Long): Double {
        val sinceReference = (utcSeconds - REFERENCE_NEW_MOON_UTC_SECONDS) / SECONDS_PER_DAY
        val age = sinceReference % SYNODIC_DAYS
        return if (age < 0) age + SYNODIC_DAYS else age
    }

    fun of(utcSeconds: Long): MoonShape = atAge(ageDays(utcSeconds))

    /** The moon [age] days after the new moon. Any number of days is fine, so a drawing can pass through a new moon on its way from one night to another. */
    fun atAge(age: Double): MoonShape = shape(age.mod(SYNODIC_DAYS))

    private fun shape(age: Double): MoonShape {
        // The lit share is half of one minus the cosine of the angle the moon has travelled since the new moon.
        val lit = ((1 - cos(2 * PI * age / SYNODIC_DAYS)) / 2).toFloat().coerceIn(0f, 1f)
        return MoonShape(lit, waxing = age < SYNODIC_DAYS / 2)
    }
}
