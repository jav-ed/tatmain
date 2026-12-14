package com.example.quran.core.design.backdrop

/**
 * What lies behind the reading text (feature R16 and R17). The names are saved in the settings file, so a
 * background is never renamed without a migration. The text always sits on a calm veil in the page color, so
 * contrast never depends on the background.
 */
enum class ReaderBackground(val displayName: String, val moves: Boolean) {
    /** The plain page color. */
    Plain("Plain", moves = false),

    /** A quiet lattice of eight-pointed stars, drawn in the ornament color. */
    Pattern("Pattern", moves = false),

    /** Olive branches that sway slowly in a breeze, drawn with vector code. */
    OliveGrove("Olive grove", moves = true),

    /** A low shoreline on the theme's paper, with small glints at the margins. */
    Stillwater("Stillwater", moves = true),
}
