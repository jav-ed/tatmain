package com.example.quran.core.design.typography

/**
 * How much room there is between the lines of the Arabic and of the translation (feature R6), chosen apart from the size.
 * [factor] multiplies the line height the text styles are built with, so Normal is the line height the app was designed
 * with. The marks above and below the Arabic letters need room: Tight is the closest that still keeps them apart.
 */
enum class LineSpacing(val displayName: String, val factor: Float) {
    Tight("Tight", 0.88f),
    Normal("Normal", 1f),
    Roomy("Roomy", 1.2f),
}
