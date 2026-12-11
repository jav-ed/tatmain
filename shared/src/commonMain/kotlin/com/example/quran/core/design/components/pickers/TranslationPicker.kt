package com.example.quran.core.design.components.pickers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.TranslationChoice

/**
 * The choice of a translation (feature S1): the language first, as underline tabs with "None" as the first of them, then the translators of that language as rows with a ring at the end, the
 * chosen one filled. Tapping a language that is already chosen keeps its translator, tapping another one takes the first translator that language has. The settings and the first-run page
 * both show this one picker, so the two never ask differently.
 */
@Composable
fun TranslationPicker(translations: List<TranslationChoice>, selectedId: String?, onPick: (id: String?) -> Unit) {
    val selected = translations.firstOrNull { it.id == selectedId }
    val languages = translations.map { it.language }.distinct()
    // "None" is the first tab, so the index of a language is one more than its place in the list of languages.
    TabsSection("Translation language", listOf("None") + languages, if (selected == null) 0 else 1 + languages.indexOf(selected.language), onSelect = { index ->
        if (index == 0) onPick(null)
        else languages[index - 1].let { language -> if (selected?.language != language) onPick(translations.first { it.language == language }.id) }
    })
    if (selected != null) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText("Translator", QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.semantics { heading() })
            Column {
                translations.filter { it.language == selected.language }.forEachIndexed { index, choice ->
                    if (index > 0) HairlineDivider()
                    ChoiceRow(choice.name, choice.id == selected.id, { onPick(choice.id) })
                }
            }
        }
    }
}
