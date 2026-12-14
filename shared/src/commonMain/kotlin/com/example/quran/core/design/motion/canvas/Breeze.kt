package com.example.quran.core.design.motion.canvas

import kotlin.math.sin

/** A gust travels across the scene, with smaller, faster movement at the tips. */
internal fun breeze(seconds: Float, across: Float, phase: Float = 0f): Float {
    val wave = seconds * 1.4f - across * 5f
    return .78f * sin(wave + phase * .2f) + .22f * sin(2.6f * wave + phase)
}
