package com.example.quran.core.design.components.pickers

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.language.words.TranslationsChooseText
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.settings.readingSummary

/** The sheet sits above the page so its search and Back stay independent of the scrolling form. */
@Composable
fun TranslationPicker(translations: List<TranslationChoice>, settings: ReadingSettings, onOpen: () -> Unit) {
    MenuRow(TranslationsChooseText.language, settings.readingSummary(translations), onOpen, icon = LucideIcons.Languages)
}
