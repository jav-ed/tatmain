package com.example.quran.core.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How many screens now take the whole window. The app provides one count and hides what belongs to the pages under such a screen (the player bar of
 * the recitation, the reading download bar) while it is above zero. The default counts for nobody.
 */
val LocalFullScreenClaims = staticCompositionLocalOf<MutableIntState> { mutableIntStateOf(0) }

/**
 * Said by a screen that takes the whole window and is not a page of its own, such as the full-screen adhan player inside the voices sheet: the reciter of a recitation
 * must not stand at its foot (owner, 2026-12-17).
 */
@Composable
fun ClaimFullScreen() {
    val claims = LocalFullScreenClaims.current
    DisposableEffect(claims) {
        claims.intValue++
        onDispose { claims.intValue-- }
    }
}
