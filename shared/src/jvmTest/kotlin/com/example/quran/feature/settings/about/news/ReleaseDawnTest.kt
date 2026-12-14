@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example.quran.feature.settings.about.news

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse

@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class ReleaseDawnTest {
    @Test
    fun dawnSettlesOnceAndReducedMotionShowsTheFinalPoseImmediately() {
        for (theme in listOf(AppTheme.Ink, AppTheme.InkNight)) {
            val moving = frames(theme, reduced = false)
            val still = frames(theme, reduced = true)
            assertFalse(moving[0].contentEquals(moving[2]), "The sun never rose in $theme")
            assertContentEquals(moving[2], moving[3], "The illustration still moves in $theme")
            for (frame in still) assertContentEquals(moving.last(), frame, "Reduced motion in $theme")
        }
    }

    private fun frames(theme: AppTheme, reduced: Boolean): List<IntArray> {
        val window = ImageComposeScene(300, 68, Density(1f, 1.65f), LayoutDirection.Rtl) {
            QuranTheme(theme, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
                CompositionLocalProvider(LocalSystemReducesMotion provides reduced) { ReleaseDawn() }
            }
        }
        try {
            return listOf(0L, 33L, 900L, 1800L).map { ms ->
                val pixels = IntArray(300 * 68)
                window.render(ms * 1_000_000L).use { it.toComposeImageBitmap().readPixels(pixels) }
                pixels
            }
        } finally {
            window.close()
        }
    }
}
