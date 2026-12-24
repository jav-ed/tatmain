package com.example.quran.core.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What the screens say about their own background, when it is not the theme's page: the system bars keep their icons readable by the background they sit on, and the theme says it for
 * every page, but the home is drawn over a sky that is dark or bright whatever the theme is. Two such screens can be there at once (a page that swipes in over the home), so each has a claim
 * of its own: the newest counts, and a screen that leaves takes back only its own. With one shared value the home, leaving under the calendar, wiped out what the calendar had said.
 */
@Stable
class SystemBarsClaims {
    internal class Claim(val isDark: Boolean)

    private val claims = mutableStateListOf<Claim>()

    /** Whether the background under the bars is dark, or null when no screen has one of its own and the theme decides. */
    val isDark: Boolean? get() = claims.lastOrNull()?.isDark

    internal fun claim(isDark: Boolean): Claim = Claim(isDark).also { claims += it }

    internal fun release(claim: Claim) { claims -= claim }
}

/** The claims of the running app. [com.example.quran.App] provides them and tells the platform; a preview or a test without the app has some of its own that nobody reads. */
val LocalSystemBarsClaims = staticCompositionLocalOf { SystemBarsClaims() }

/** While this is in the composition the system bars are set for a screen whose own background is dark ([isDark]) or bright. It takes its claim back when it leaves. */
@Composable
fun SystemBarsFor(isDark: Boolean) {
    val claims = LocalSystemBarsClaims.current
    DisposableEffect(claims, isDark) {
        val claim = claims.claim(isDark)
        onDispose { claims.release(claim) }
    }
}
