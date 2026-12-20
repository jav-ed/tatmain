package com.example.quran.core.design.components.controls.seek.selector

import com.example.quran.core.design.components.controls.seek.lens.LENS_GAP

enum class SelectorBackground(val title: String) {
    Glass("Glass"), Olive("Olive"), Mosque("Mosque"), Dunes("Dunes"), Coast("Coast")
}

/** A preset remembers its own artwork. Changing the picture never changes how the drag works. */
data class SelectorChoice(
    val style: SelectorStyle = SelectorStyle.Horizon,
    val backgrounds: Map<SelectorStyle, SelectorBackground> = emptyMap(),
) {
    val background: SelectorBackground get() = backgrounds[style] ?: style.original

    fun withBackground(picture: SelectorBackground): SelectorChoice =
        copy(backgrounds = if (picture == style.original) backgrounds - style else backgrounds + (style to picture))
}

enum class SelectorStyle(
    val title: String,
    val original: SelectorBackground,
    internal val heightDp: Int,
    val guidance: String,
) {
    Horizon("Horizon", SelectorBackground.Glass, 244, "Slide above the dial to cancel."),
    Bookmark("Bookmark", SelectorBackground.Olive, 168, "Slide to the ribbon marked × to cancel."),
    Dusk("Dusk", SelectorBackground.Mosque, 184, "Slide to “Keep” beside your current ayah number to cancel.");

    /** Coordinates in dp from the leading edge and the top of the player. A little slack prevents flicker at the boundary. */
    internal fun cancels(x: Float, y: Float, width: Float, armed: Boolean): Boolean {
        val top = y + heightDp + LENS_GAP.value
        val slack = if (armed) 10f else 0f
        return when (this) {
            Horizon -> top <= 73f + slack
            Bookmark -> width - x in (11f - slack)..(88f + slack) && top in (-18f - slack)..(76f + slack)
            Dusk -> x in -slack..(148f + slack) && top in (-16f - slack)..(52f + slack)
        }
    }
}
