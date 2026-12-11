package com.example.quran.core.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How a screen tells the platform what its own background is, when it is not the theme's page: the system bars keep their icons readable by the background they sit on, and the
 * theme says it for every page, but the home is drawn over a sky that is dark or bright whatever the theme is. [App] provides the way to tell it; the default does nothing.
 */
val LocalSystemBarsOverride = staticCompositionLocalOf<(isDark: Boolean?) -> Unit> { {} }

/** While this is in the composition the system bars are set for a screen whose own background is dark ([isDark]) or bright, and the theme's choice returns when it leaves. */
@Composable
fun SystemBarsFor(isDark: Boolean) {
    val override = LocalSystemBarsOverride.current
    DisposableEffect(isDark) {
        override(isDark)
        onDispose { override(null) }
    }
}
