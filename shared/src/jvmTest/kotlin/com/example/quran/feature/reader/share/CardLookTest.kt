package com.example.quran.feature.reader.share

import androidx.compose.ui.graphics.Color
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every colour the card puts on a look's background can be read: the WCAG contrast ratio, the same measure the app's themes are held to. */
class CardLookTest {
    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = luminance(a).let { la -> luminance(b).let { lb -> maxOf(la, lb) to minOf(la, lb) } }
        return (light + 0.05) / (dark + 0.05)
    }

    @Test
    fun theArabicIsReadAtTheStrictestLevelOnEveryLook() {
        CardLook.entries.forEach { assertTrue(contrast(it.text, it.background) >= 7.0, "${it.label}: the Arabic text") }
    }

    @Test
    fun theTranslationTheCreditsAndThePlaceAreReadableOnEveryLook() {
        CardLook.entries.forEach {
            assertTrue(contrast(it.secondary, it.background) >= 4.5, "${it.label}: the translation and the credits")
            assertTrue(contrast(it.ornament, it.background) >= 4.5, "${it.label}: the place and the name")
        }
    }
}
