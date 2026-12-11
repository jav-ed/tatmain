package com.example.quran.core.design.typography

import androidx.compose.ui.text.font.FontFamily
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The room between lines (R6) changes the line height of the Arabic and the translation and nothing else. */
class LineSpacingTest {
    private fun styles(spacing: LineSpacing, arabicSize: Float = 30f, translationSize: Float = 16f) =
        quranTypography(FontFamily.Default, arabicSize, translationSize, TranslationFace.Default, spacing)

    @Test
    fun normalIsTheLineHeightTheAppWasDesignedWith() {
        assertEquals(styles(LineSpacing.Normal).arabic.lineHeight, quranTypography(FontFamily.Default, 30f, 16f, TranslationFace.Default).arabic.lineHeight)
    }

    @Test
    fun tightIsCloserAndRoomyIsWiderForBothTexts() {
        val tight = styles(LineSpacing.Tight)
        val normal = styles(LineSpacing.Normal)
        val roomy = styles(LineSpacing.Roomy)

        assertTrue(tight.arabic.lineHeight.value < normal.arabic.lineHeight.value && normal.arabic.lineHeight.value < roomy.arabic.lineHeight.value)
        assertTrue(tight.translation.lineHeight.value < normal.translation.lineHeight.value && normal.translation.lineHeight.value < roomy.translation.lineHeight.value)
    }

    @Test
    fun theSizeOfTheTextIsNotTouched() {
        for (spacing in LineSpacing.entries) {
            assertEquals(styles(LineSpacing.Normal).arabic.fontSize, styles(spacing).arabic.fontSize, "Arabic size with ${spacing.name}")
            assertEquals(styles(LineSpacing.Normal).translation.fontSize, styles(spacing).translation.fontSize, "translation size with ${spacing.name}")
        }
    }

    @Test
    fun evenTheTightestLineStaysTallerThanTheLetters() {
        val tight = styles(LineSpacing.Tight, arabicSize = 52f)

        assertTrue(tight.arabic.lineHeight.value > tight.arabic.fontSize.value * 1.5f, "the marks above and below the letters need room")
    }
}
