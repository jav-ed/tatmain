package com.example.quran.feature.settings.about.credits.source

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.design.typography.translationStyle
import com.example.quran.core.model.translation.TranslationChoice

// The translator's name is imported data: it is set in the face of its own translation (Nastaliq for Urdu), so its letters are drawn as they are written.
@Composable
internal fun TranslatorList(translations: List<TranslationChoice>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        translations.forEach { choice ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                QuranText(choice.languageName, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.width(LANGUAGE_COLUMN).alignByBaseline())
                QuranText(choice.name, translationStyle(translationFace(choice.id), TRANSLATOR_SIZE), modifier = Modifier.weight(1f).alignByBaseline())
            }
        }
    }
}

private val LANGUAGE_COLUMN = 96.dp
private const val TRANSLATOR_SIZE = 14f
