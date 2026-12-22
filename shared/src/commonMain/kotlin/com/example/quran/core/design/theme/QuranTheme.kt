package com.example.quran.core.design.theme

import com.example.quran.core.design.theme.contract.Parts
import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.quran.core.design.typography.QuranTypography

private val LocalColors = staticCompositionLocalOf<QuranColors> { error("QuranTheme is missing: wrap the screen in QuranTheme { }") }
private val LocalTypography = staticCompositionLocalOf<QuranTypography> { error("QuranTheme is missing: wrap the screen in QuranTheme { }") }
private val LocalParts = staticCompositionLocalOf<Parts> { error("QuranTheme is missing: wrap the screen in QuranTheme { }") }

/** Read the current colors, type and drawn parts with `QuranTheme.colors`, `QuranTheme.typography` and `QuranTheme.parts`. */
object QuranTheme {
    val colors: QuranColors
        @Composable @ReadOnlyComposable get() = LocalColors.current

    val typography: QuranTypography
        @Composable @ReadOnlyComposable get() = LocalTypography.current

    val parts: Parts
        @Composable @ReadOnlyComposable get() = LocalParts.current
}

/** Scope a live type preview to its reader, without invalidating the app theme on every pointer event. */
@Composable
internal fun TypographyPreview(typography: QuranTypography, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTypography provides typography, content = content)
}

/** The [colors] of one page, where its ground asks for another veil than the theme's. */
@Composable
internal fun PageColors(colors: QuranColors, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalColors provides colors, content = content)
}

/** Provides the colors of [theme], the type styles, the drawn parts of its look and the way a tappable thing answers a touch to everything inside it. */
@Composable
fun QuranTheme(theme: AppTheme, typography: QuranTypography, content: @Composable () -> Unit) {
    val colors = theme.colors
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalTypography provides typography,
        LocalParts provides theme.look.parts,
        LocalIndication provides remember(colors.text) { QuranIndication(colors.text) },
        content = content,
    )
}
