package com.example.quran.core.design.backdrop

import com.example.quran.core.language.words.LookScenesText

/**
 * What lies behind the reading text (feature R16 and R17). The names are saved in the settings file, so a
 * background is never renamed without a migration. The text always sits on a calm veil in the page color, so
 * contrast never depends on the background.
 */
enum class ReaderBackground(private val displayNameWords: () -> String, val moves: Boolean) {
    /** The plain page color. */
    Plain({ LookScenesText.plain }, moves = false),

    /** The scene of the Home with its light and its movement, behind a veil made for it ([com.example.quran.core.design.backdrop.scene.over]; owner, 2026-12-22). */
    HomeScene({ LookScenesText.homeScene }, moves = true),

    /** A quiet lattice of eight-pointed stars, drawn in the ornament color. */
    Pattern({ LookScenesText.pattern }, moves = false),

    /** Olive branches on the theme's paper, bending in one breeze: an animation of our own. */
    OliveGrove({ LookScenesText.oliveGrove }, moves = true),

    /** The painted mountain lake with its water shader, in the light of the hour, whatever scene the Home has (owner, 2026-12-22). A small download, fetched when it is chosen. */
    Stillwater({ LookScenesText.stillwater }, moves = true);

    val displayName: String get() = displayNameWords()

    /** Whether it is a picture that goes on to the foot of the screen, under the player bar that floats there. */
    val fillsTheScreen: Boolean get() = this == HomeScene || this == OliveGrove || this == Stillwater
}
