package com.example.quran.feature.settings

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pickers.LanguagePicker
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsLanguageText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.settings.ReadingSettings

/** The language of the app's own words. The page changes with the choice at once, so the reader sees what they picked. */
@Composable
fun LanguageScreen(settings: ReadingSettings, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit, onBack: () -> Unit) {
    PageScaffold(title = SharedPagesText.language, onBack = onBack) {
        QuranText(SettingsLanguageText.translationsApart, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        LanguagePicker(settings.interfaceLanguage, follow = true) { language -> onChange { it.copy(interfaceLanguage = language) } }
    }
}
