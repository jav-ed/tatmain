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
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.fonts.FontSnapshot
import com.example.quran.core.language.words.DownloadsFontsText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.settings.ReadingSettings

/** A declared bundled face is used only by this recovery page; the missing reading choice is never substituted or saved silently. */
@Composable
fun FontRecoveryScreen(settings: ReadingSettings, fonts: FontSnapshot, onChange: (((ReadingSettings) -> ReadingSettings) -> Unit)?, opening: Boolean = false) {
    check(fonts.checked) { "Font recovery requires a completed font check" }
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val downloads = LocalFontDownloads.current
    Box(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.pageSide),
            verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
            QuranText(DownloadsFontsText.missing, typography.title)
            QuranText(DownloadsFontsText.usesFigtree, typography.caption, color = colors.textSecondary)
            fonts.missing(settings).forEach { font ->
                HairlineDivider()
                QuranText(font.displayName, typography.entry)
                QuranText(fonts.problems.getValue(font), typography.body)
                val purposes = listOfNotNull(DownloadsFontsText.theInterface.takeIf { settings.interfaceFont == font }, DownloadsFontsText.theTranslations.takeIf { settings.translationFont == font }).reduce(SharedStatesText::and)
                QuranText(DownloadsFontsText.chosenFor(purposes), typography.caption, color = colors.textSecondary)
                if (onChange != null) {
                    if (downloads != null) PrimaryButton(SharedActionsText.getThese(font.displayName), { downloads.open(font, null) }, Modifier.fillMaxWidth())
                    else QuranText(DownloadsFontsText.unavailable, typography.caption, color = colors.textSecondary)
                    TextButton(DownloadsFontsText.useFigtree, { onChange { it.replaceFont(font, LatinFont.Figtree) } })
                    TextButton(DownloadsFontsText.useSystem, { onChange { it.replaceFont(font, LatinFont.System) } })
                } else QuranText(if (opening) DownloadsFontsText.stillOpening else DownloadsFontsText.openApp, typography.caption, color = colors.textSecondary)
            }
        }
    }
}

private fun ReadingSettings.replaceFont(missing: LatinFont, replacement: LatinFont): ReadingSettings = copy(
    interfaceFont = if (interfaceFont == missing) replacement else interfaceFont,
    translationFont = if (translationFont == missing) replacement else translationFont,
)
