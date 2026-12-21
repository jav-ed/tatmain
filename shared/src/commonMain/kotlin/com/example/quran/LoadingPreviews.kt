package com.example.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.fonts.FontRecoveryScreen
import com.example.quran.core.design.components.loading.LoadingScreen
import com.example.quran.core.design.components.loading.ReadingLoaderBar
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.design.typography.typography
import com.example.quran.core.download.ReadingLoad
import com.example.quran.core.download.ReadingLoader
import com.example.quran.core.fonts.FontSnapshot
import com.example.quran.core.fonts.LocalDownloadedFonts
import com.example.quran.core.settings.ReadingSettings
import kotlinx.coroutines.flow.MutableStateFlow

// The two moments of the start that the offscreen driver cannot hold, drawn on their own for its pictures (desktop_Setup.md).

/**
 * The splash on its own, dressed with the saved choices of [settings] as the app dresses it once they are read. The offscreen driver cannot hold the app in its loading state, so it shows this to photograph
 * what every reader sees first (`splash: on`, see desktop_Setup.md).
 */
@Composable
fun SplashPreview(settings: ReadingSettings, platform: PlatformServices) {
    val fonts = LocalDownloadedFonts.current
    val missing = fonts.missing(settings).isNotEmpty()
    QuranTheme(settings.themeFor(platform.systemIsDark()), typography = (if (missing) settings.copy(interfaceFont = LatinFont.Figtree, translationFont = LatinFont.System) else settings).typography()) {
        CompositionLocalProvider(LocalSystemReducesMotion provides platform.systemReducesMotion()) {
            if (missing) FontRecoveryScreen(settings, FontSnapshot(checked = true, problems = fonts.missing(settings).associateWith { "This splash preview has no installed copy of the selected font." }), null) else LoadingScreen()
        }
    }
}

/**
 * The bar of the first-run loader on its own, over the page, in moments of the first start that the driver cannot hold (`loader: checking`, or every moment one under the other with
 * `loader: all`, see desktop_Setup.md): the steps pass in milliseconds on a fast line. It is the same bar the app shows, with a loader that stands still.
 */
@Composable
fun LoaderPreview(loads: List<ReadingLoad>, settings: ReadingSettings, platform: PlatformServices) {
    QuranTheme(settings.themeFor(platform.systemIsDark()), settings.typography()) {
        CompositionLocalProvider(LocalSystemReducesMotion provides platform.systemReducesMotion()) {
            Column(Modifier.fillMaxSize().background(QuranTheme.colors.background)) {
                Box(Modifier.weight(1f))
                loads.forEachIndexed { index, load ->
                    ReadingLoaderBar(ReadingLoader(MutableStateFlow(load)) { }, onOpenDownloads = { }, hidden = false, aboveSystemBar = index == loads.lastIndex)
                }
            }
        }
    }
}
