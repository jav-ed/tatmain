package com.example.quran.core.design.gestures

import com.example.quran.core.language.words.HomeText
import kotlinx.serialization.Serializable
import kotlin.math.abs

/**
 * The way a finger travels over a screen. It is also the way it brings a view over the screen (a slide up brings a sheet from the bottom, [com.example.quran.core.design.components.overview.OverviewSlides]),
 * and what each way brings is the choice of the screen: the reader of the home chooses it ([com.example.quran.core.home.HomeSettings]). The ways are places on the glass, which does not turn round in a
 * right-to-left layout, so none of them is mirrored.
 */
@Serializable
enum class FingerDirection {
    Up,
    Right,
    Left,
    Down;

    val label: String get() = when (this) {
        Up -> HomeText.slideUp
        Right -> HomeText.slideRight
        Left -> HomeText.slideLeft
        Down -> HomeText.slideDown
    }

    /**
     * How far a movement of [dx] across and [dy] down (screen coordinates, down is positive) goes this way: positive towards where a finger of this direction goes, negative back. It serves
     * positions and speeds alike, so the way in and the way back of a view are one rule: back is the same number, the other sign.
     */
    fun along(dx: Float, dy: Float): Float = when (this) {
        Up -> -dy
        Down -> dy
        Right -> dx
        Left -> -dx
    }

    companion object {
        /** The direction of the dominant axis of a finger that has travelled [dx] across and [dy] down (screen coordinates, down is positive). A tie goes to the vertical. */
        fun of(dx: Float, dy: Float): FingerDirection = when {
            abs(dx) > abs(dy) -> if (dx > 0) Right else Left
            else -> if (dy > 0) Down else Up
        }
    }
}
