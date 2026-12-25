package com.example.quran.entries.dua

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.quran.core.app.AppState
import com.example.quran.core.design.components.loading.QuranTextPart
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import com.example.quran.feature.reader.ayah.rememberSavedAyahs
import com.example.quran.feature.reader.ayah.AyahInColumn
import com.example.quran.feature.reader.ayah.translation.shownTranslations

/**
 * The text of a passage of the Quran for a dua, as the reader shows it and as the reader chose to see it: ayah by ayah, each in the layout the reader chose (only the Arabic, only the translations with the
 * number of the ayah in front, or the Arabic with the translations under it), in the script, the translations and the type the reader chose, exactly as imported. The ayah is set by the same pieces as the
 * reader's and the player sheet's ([AyahInColumn], [shownTranslations]), so a change there reaches the cards of the duas too, and a translation that is still loading says so in the reader's own words. An ayah
 * the reader saved has the reader's mark for it. It lives here because the features never import each other: the duas feature is handed this and never holds Quran text.
 */
@Composable
internal fun DuaPassageText(state: AppState.Ready, passage: SavedPassage) = QuranTextPart(state.text) { quran ->
    val savedAyahs = rememberSavedAyahs(state.favorites, state.metadata)
    val settings = state.settings
    val translations = shownTranslations(state)
    val arabic = quran.arabicIn(settings.arabicFont.script).surah(passage.surah)
    val texts = translations.textsOf(state, passage.surah)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        for (ayah in passage.first.ayah..passage.last.ayah) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                val saved = savedAyahs.contains(AyahRef(passage.surah, ayah))
                AyahInColumn(settings.layout, ayah, arabic[ayah - 1], translations.linesOf(texts, ayah - 1), settings.digits, saved)
            }
        }
    }
}
