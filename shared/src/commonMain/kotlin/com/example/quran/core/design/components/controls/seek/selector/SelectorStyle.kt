package com.example.quran.core.design.components.controls.seek.selector

import com.example.quran.core.design.components.controls.seek.lens.LENS_GAP

/** The same dimensions position the artwork and the cancellation targets above the player bar. */
enum class SelectorStyle(val title: String, internal val heightDp: Int, val guidance: String) {
    Horizon("Horizon", 244, "Slide above the dial to cancel."),
    Bookmark("Bookmark", 168, "Slide to the ribbon marked × to cancel.");

    /** Coordinates in dp from the leading edge and the top of the player. A little slack prevents flicker at the boundary. */
    internal fun cancels(x: Float, y: Float, width: Float, armed: Boolean): Boolean {
        val top = y + heightDp + LENS_GAP.value
        val slack = if (armed) 10f else 0f
        return when (this) {
            Horizon -> top <= 73f + slack
            Bookmark -> width - x in (11f - slack)..(88f + slack) && top in (-18f - slack)..(76f + slack)
        }
    }
}
