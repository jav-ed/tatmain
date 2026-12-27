@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example.quran.core.design.backdrop

import androidx.compose.runtime.CompositionLocalProvider
import com.example.quran.core.design.backdrop.scene.LocalPageScenes
import com.example.quran.core.design.backdrop.scene.OnBackground
import com.example.quran.core.design.backdrop.scene.PageScenes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.theme.contrastRatio
import com.example.quran.core.design.typography.TranslationFace
import com.example.quran.core.design.typography.quranTypography
import kotlin.test.Test
import kotlin.test.assertTrue

@org.junit.experimental.categories.Category(com.example.quran.testing.UiTests::class)
class ReaderBackgroundContrastTest {
    @Test
    fun primaryInkStaysReadableOnEveryVeiledPage() {
        for (theme in AppTheme.entries) for (picture in ReaderBackground.entries - setOf(ReaderBackground.HomeScene, ReaderBackground.Stillwater)) {
            val colors = theme.colors
            val window = ImageComposeScene(WIDTH, HEIGHT, Density(DENSITY), LayoutDirection.Ltr) {
                QuranTheme(theme, quranTypography(FontFamily.Default, 32f, 17f, TranslationFace.Default)) {
                    // The two scenes are measured in SceneVeilTest.
                    CompositionLocalProvider(LocalPageScenes provides PageScenes(home = null, lake = null)) {
                        OnBackground(picture) {
                            Box(Modifier.fillMaxSize().background(QuranTheme.colors.background)) {
                                Backdrop(picture, animate = false)
                                Box(Modifier.fillMaxSize().background(QuranTheme.colors.veil))
                            }
                        }
                    }
                }
            }
            val pixels = IntArray(WIDTH * HEIGHT)
            try {
                window.render(0L).use { it.toComposeImageBitmap().readPixels(pixels) }
            } finally {
                window.close()
            }
            // Sample paper, never the glyphs. The same layout can put words anywhere as it scrolls.
            val lowest = pixels.toSet().minOf { contrastRatio(colors.text, Color(it)) }
            assertTrue(lowest >= 4.5, "$theme / $picture has minimum primary text contrast $lowest")
        }
    }

    private companion object {
        // Half of the pixels of each side: the same layout and the same colours in a quarter of the time.
        const val DENSITY = 0.5f
        const val WIDTH = 180
        const val HEIGHT = 390
    }
}
