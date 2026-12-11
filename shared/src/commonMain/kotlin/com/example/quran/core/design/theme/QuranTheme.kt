package com.example.quran.core.design.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.quran.core.design.typography.QuranTypography

private val LocalColors = staticCompositionLocalOf<QuranColors> { error("QuranTheme is missing: wrap the screen in QuranTheme { }") }
private val LocalTypography = staticCompositionLocalOf<QuranTypography> { error("QuranTheme is missing: wrap the screen in QuranTheme { }") }

/** Read the current colors and type with `QuranTheme.colors` and `QuranTheme.typography`. */
object QuranTheme {
    val colors: QuranColors
        @Composable @ReadOnlyComposable get() = LocalColors.current

    val typography: QuranTypography
        @Composable @ReadOnlyComposable get() = LocalTypography.current
}

/** Provides the colors of a theme, the type styles and the way a tappable thing answers a touch to everything inside it. */
@Composable
fun QuranTheme(colors: QuranColors, typography: QuranTypography, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalTypography provides typography,
        LocalIndication provides remember(colors.text) { QuranIndication(colors.text) },
        content = content,
    )
}
