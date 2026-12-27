package com.example.quran.core.design.components.pickers

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.ChoiceRows
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.InterfaceLanguages
import com.example.quran.core.language.words.InterfaceLanguage
import com.example.quran.core.language.words.SettingsLanguageText

/**
 * The languages of the app's own words, each by its own name, so a reader finds theirs in a page they cannot read. [follow] adds "Like the phone" (null in [chosen]), for the settings;
 * the first question of the app leaves it out, has the language of the phone selected and says so.
 */
@Composable
fun LanguagePicker(chosen: InterfaceLanguage?, follow: Boolean, onChoose: (InterfaceLanguage?) -> Unit) {
    val choices: List<InterfaceLanguage?> = (if (follow) listOf(null) else emptyList()) + InterfaceLanguages.offered
    ChoiceRows(choices) { language ->
        val line = when {
            language == null -> SettingsLanguageText.followPhoneLine(InterfaceLanguages.forPhone.ownName)
            else -> listOfNotNull(
                SettingsLanguageText.phoneLanguage.takeIf { !follow && language.tag == InterfaceLanguages.phoneTag },
                SettingsLanguageText.partly.takeIf { !language.complete },
            ).joinToString(" · ").ifEmpty { null }
        }
        ChoiceRow(title = language?.ownName ?: SettingsLanguageText.followPhone, selected = chosen == language, onClick = { onChoose(language) }) {
            line?.let { QuranText(it, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary) }
        }
    }
}
