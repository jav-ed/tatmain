package com.example.quran.core.scene.web

/**
 * The backgrounds of Tatmain_Web (first the adhan's, offered on the home too since 2026-12-18), by the id of their download pack, with the scene file and
 * where the painting is anchored when the screen crops it. The anchors are the website's CSS object-position
 * (Tatmain_Web src/Styles/Pages/Adhan/Fjord/landscapes.css and fjord.css): upright phones 50% 80%, the Fjord
 * 28% 60%; wide screens the place's --focus at 82%, the Fjord 24% 62%. Al-Aqsa draws the whole screen itself.
 */
enum class WebPlace(val pack: String, val file: String, private val focusWide: Float) {
    Aqsa("background:aqsa", "aqsa", .5f),
    AqsaBlue("background:aqsa-blue", "aqsa", .5f),
    Makkah("background:makkah", "makkah", .54f),
    Madinah("background:madinah", "madinah", .94f),
    Java("background:java", "java", .85f),
    Sahel("background:sahel", "sahel", .62f),
    Andalusia("background:andalusia", "andalusia", .96f),
    Dusk("background:dusk", "dusk", .96f),
    Fjord("background:fjord", "fjord", .24f),
    ;

    val aqsa get() = this == Aqsa || this == AqsaBlue

    /** Where the cropped painting is anchored, as fractions of the room left over on each axis. */
    fun focus(portrait: Boolean): Pair<Float, Float> = when {
        this == Fjord -> if (portrait) .28f to .6f else .24f to .62f
        portrait -> .5f to .8f
        else -> focusWide to .82f
    }

    companion object {
        fun of(pack: String): WebPlace? = entries.firstOrNull { it.pack == pack }
    }
}
