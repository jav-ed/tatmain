package com.example.quran.feature.settings.reading.controls.typography

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.downloads.pack.fraction
import com.example.quran.core.design.components.downloads.pack.mark
import com.example.quran.core.design.components.fonts.LocalFontDownloads
import com.example.quran.core.design.components.pickers.TabsSection
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.ChoiceRows
import com.example.quran.core.design.components.downloads.pack.PackRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.design.typography.family
import com.example.quran.core.design.typography.supportsLatinFont
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.design.typography.translationStyle
import com.example.quran.core.download.actionWord
import com.example.quran.core.download.formatBytes
import com.example.quran.core.download.model.PackState
import com.example.quran.core.download.rowWords
import com.example.quran.core.fonts.FontCatalog
import com.example.quran.core.fonts.LocalDownloadedFonts
import com.example.quran.core.language.words.SettingsChoicesText
import com.example.quran.core.language.words.SettingsReadingText
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.settings.reading.TextSample

/** In Settings, both uses share the same list. Aa opens that list directly for the chosen use. */
@Composable
fun LatinFontChoice(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit) {
    // Where the reader is looking, not a setting: kept over a rotation and not saved.
    var tab by rememberSaveable { mutableIntStateOf(INTERFACE) }
    val forTranslation = tab == TRANSLATION
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        TabsSection(SettingsReadingText.latin, listOf(SettingsReadingText.interfaceFont, SettingsChoicesText.translation), tab, { tab = it })
        LatinFontRows(settings, forTranslation, onChange, sample = null)
    }
}

/** A common specimen makes two faces comparable. Optional faces stay in a separate download group until verified. */
@Composable
internal fun LatinFontRows(
    settings: ReadingSettings,
    forTranslation: Boolean,
    onChange: ((ReadingSettings) -> ReadingSettings) -> Unit,
    sample: TextSample?,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val chosen = if (forTranslation) settings.translationFont else settings.interfaceFont
    val fonts = LocalDownloadedFonts.current
    val downloads = LocalFontDownloads.current
    val states = downloads?.center?.states?.collectAsState()?.value
    val removing = downloads?.center?.removalState?.collectAsState()?.value?.ids.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        val (installed, pending) = LatinFont.entries.partition { fonts.available(it) && FontCatalog.ID_PREFIX + it.name !in removing }
        val id = settings.translationId
        val useTranslation = forTranslation && sample?.translation != null && installed.all { it.supportsLatinFont(id) }
        val words = if (useTranslation) checkNotNull(sample.translation) else "Continue reading where you left off."
        ChoiceRows(installed) { font ->
            val style = if (forTranslation) {
                // The sample uses the same scale and spacing as the reader.
                translationStyle(translationFace(if (useTranslation) id else "en", font), settings.translationSize, settings.lineSpacing)
            } else typography.body.copy(fontFamily = font.family() ?: FontFamily.Default)
            ChoiceRow(
                title = font.displayName,
                selected = font == chosen,
                onClick = {
                    // A stale row can be tapped just as bulk cleanup starts. Reopen acquisition instead of saving a face being removed.
                    if (downloads?.center?.removalState?.value?.ids?.contains(FontCatalog.ID_PREFIX + font.name) == true) downloads.open(font, forTranslation)
                    else onChange { if (forTranslation) it.copy(translationFont = font) else it.copy(interfaceFont = font) }
                },
                titleStyle = typography.caption,
            ) {
                QuranText(words, style)
            }
        }
        if (pending.isNotEmpty()) {
            QuranText(SettingsReadingText.moreFonts, typography.label, color = colors.ornamentText)
            Column {
                pending.forEachIndexed { index, font ->
                    if (index > 0) HairlineDivider()
                    val pack = downloads?.center?.pack(FontCatalog.ID_PREFIX + font.name)
                    val state = pack?.let { states?.getValue(it.id) }
                    if (pack != null && state != null) PackRow(
                        title = font.displayName,
                        line = if (state == PackState.NotYet) formatBytes(pack.bytes) else if (state == PackState.Ready) SettingsReadingText.checkingFont else pack.rowWords(state, builtIn = false),
                        mark = state.mark(pack), progress = state.fraction(pack), action = state.actionWord(),
                        onClick = { downloads.open(font, forTranslation) }, onAction = { downloads.action(font, forTranslation) },
                        lineStyle = typography.caption.copy(textDirection = TextDirection.ContentOrLtr),
                    ) else QuranText(SettingsReadingText.unavailable(font.displayName), typography.body)
                }
            }
        }
        QuranText(
            if (forTranslation) SettingsReadingText.translationFontLine
            else SettingsReadingText.interfaceFontLine,
            typography.caption.copy(textDirection = TextDirection.ContentOrLtr),
            color = colors.textSecondary,
        )
    }
}

private const val INTERFACE = 0
private const val TRANSLATION = 1
