package com.example.quran.feature.reader.actions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.language.words.ReaderActionsText
import com.example.quran.core.language.words.ReaderPageText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.translations.mistakes.MistakeHere
import com.example.quran.core.design.components.text.MistakeNotice
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.sheets.SheetSurface
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.reader.ayah.translation.TranslationLineText
import com.example.quran.core.design.typography.translationFace
import com.example.quran.core.design.typography.translationStyle
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SurahInfo
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings

/**
 * One ayah in every bundled translation, one under the other (feature S2), to see how the translators differ. The Arabic is on top, as
 * imported. Each translation is set in the type its language needs, at the size the reader chose, and is read once and shown as it is.
 * A translation that is still being read says so. [load] reads a translation by its id.
 */
@Composable
fun CompareTranslationsSheet(
    surah: SurahInfo,
    ayah: Int,
    arabic: String,
    choices: List<TranslationChoice>,
    settings: ReadingSettings,
    load: suspend (id: String) -> Translation,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val loaded = remember { mutableStateMapOf<String, Translation>() }
    LaunchedEffect(choices) { choices.forEach { loaded[it.id] = load(it.id) } }
    // The frame does not scroll: the title stays in place, and only the translations under it scroll.
    SheetSurface(modifier, maxHeight = MAX_SHEET_HEIGHT, scrolls = false) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                QuranText(ReaderActionsText.translationsOf(ayah), typography.title)
                QuranText("${surah.number}. ${surah.transliteratedName}", typography.caption, color = colors.textSecondary)
            }
            IconSymbolButton(LucideIcons.X, SharedPagesText.close, onClose)
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            QuranText(arabic, typography.arabic, modifier = Modifier.fillMaxWidth())
            choices.forEach { choice ->
                HairlineDivider()
                QuranText(choice.label, typography.caption, color = colors.textSecondary)
                val translation = loaded[choice.id]
                if (translation == null) {
                    QuranText(ReaderPageText.loadingTranslation, typography.caption, color = colors.textSecondary)
                } else {
                    val ref = AyahRef(surah.number, ayah)
                    translation.mistakes.at(ref)?.let { MistakeNotice(MistakeHere(choice.id, ref, it), link = null) }
                    TranslationLineText(
                        translation.lines.ayah(ref),
                        translationStyle(translationFace(choice.id, settings.translationFont), settings.translationSize, settings.lineSpacing).copy(textDirection = TextDirection.Content),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

// The sheet grows with the translations and then scrolls inside, so the dim layer and the way out stay in reach.
private val MAX_SHEET_HEIGHT = 640.dp
