package com.example.quran.core.design.components.fonts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.fonts.FontSnapshot
import com.example.quran.core.settings.ReadingSettings

/** A declared bundled face is used only by this recovery page; the missing reading choice is never substituted or saved silently. */
@Composable
fun FontRecoveryScreen(settings: ReadingSettings, fonts: FontSnapshot, onChange: (((ReadingSettings) -> ReadingSettings) -> Unit)?, opening: Boolean = false) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val downloads = LocalFontDownloads.current
    Box(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.pageSide),
            verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            QuranText(if (!fonts.checked) "Checking your fonts" else "A chosen font is missing", typography.title)
            QuranText("This page uses Figtree. Your saved font choices are kept.", typography.caption, color = colors.textSecondary)
            if (!fonts.checked) {
                QuranText("Checking the downloaded files before opening your reading.", typography.body)
            } else {
                fonts.missing(settings).forEach { font ->
                    HairlineDivider()
                    QuranText(font.displayName, typography.entry)
                    QuranText(fonts.problems.getValue(font), typography.body)
                    val purposes = listOfNotNull("the interface".takeIf { settings.interfaceFont == font }, "translations".takeIf { settings.translationFont == font }).joinToString(" and ")
                    QuranText("Chosen for $purposes.", typography.caption, color = colors.textSecondary)
                    if (onChange != null) {
                        if (downloads != null) PrimaryButton("Get ${font.displayName}", { downloads.open(font, null) }, Modifier.fillMaxWidth())
                        else QuranText("Downloads are unavailable on this device.", typography.caption, color = colors.textSecondary)
                        TextButton("Use Figtree instead", { onChange { it.replaceFont(font, LatinFont.Figtree) } })
                        TextButton("Use the system font instead", { onChange { it.replaceFont(font, LatinFont.System) } })
                    } else QuranText(if (opening) "The app is still opening. Your font choices are available here when it is ready." else "Open the app to restore the download or choose a bundled face.", typography.caption, color = colors.textSecondary)
                }
            }
        }
    }
}

private fun ReadingSettings.replaceFont(missing: LatinFont, replacement: LatinFont): ReadingSettings = copy(
    interfaceFont = if (interfaceFont == missing) replacement else interfaceFont,
    translationFont = if (translationFont == missing) replacement else translationFont,
)
