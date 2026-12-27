package com.example.quran.feature.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.pickers.LanguagePicker
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.InterfaceLanguages
import com.example.quran.core.language.Words
import com.example.quran.core.language.words.InterfaceLanguage
import com.example.quran.core.language.words.WelcomeText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.translation.firstIn

/** The first question of the app. The language of the phone is selected where we have it, so most readers only go on. A tap changes the page at once. */
@Composable
internal fun WelcomeLanguage(settings: ReadingSettings, translations: List<TranslationChoice>, onChange: ((ReadingSettings) -> ReadingSettings) -> Unit, onContinue: () -> Unit) {
    LaunchedEffect(Unit) {
        val suggested = InterfaceLanguages.suggested
        // Also where the app speaks it already: the translation in the reader's language comes along. An English phone needs neither.
        if (settings.interfaceLanguage == null && suggested != null && suggested != InterfaceLanguage.English) onChange { it.speaking(suggested, translations) }
    }
    Box(Modifier.fillMaxSize().background(QuranTheme.colors.background).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.pageSide, vertical = Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.l),
            ) {
                QuranText(WelcomeText.chooseLanguage, QuranTheme.typography.title, Modifier.semantics { heading() })
                QuranText(WelcomeText.chooseLanguageLine, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
                LanguagePicker(settings.interfaceLanguage ?: Words.language, follow = false) { language -> onChange { it.speaking(checkNotNull(language) { "Only the settings offer to follow the phone" }, translations) } }
            }
            StartBar(WelcomeText.continueOn, onContinue)
        }
    }
}

// Only here, before the first reading, the translation comes along with the language: one that is on the phone already. The next page shows it and lets the reader choose another. Later the two are apart.
private fun ReadingSettings.speaking(language: InterfaceLanguage, translations: List<TranslationChoice>): ReadingSettings {
    val translation = if (language == InterfaceLanguage.English) ReadingSettings().translationId else translations.firstIn(language)?.id ?: translationId
    return copy(interfaceLanguage = language, translationId = translation, extraTranslationIds = extraTranslationIds.filter { it != translation })
}
