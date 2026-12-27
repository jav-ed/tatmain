package com.example.quran.feature.personal.saved

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PersonalSavedText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.feature.personal.EmptyState
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.rows.places.PassageRow
import com.example.quran.core.design.components.rows.places.placeLine
import com.example.quran.core.design.components.rows.places.placeWords
import com.example.quran.core.design.components.rows.remove.RemoveAsk
import com.example.quran.core.design.components.rows.remove.RemovableRow
import com.example.quran.core.design.components.rows.remove.RemoveSheet
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage

/**
 * The places the reader saved, in the order of the Quran. Each row is an ayah or a run of ayat: the surah, which ayat, and a tap
 * opens the reader there (a run is marked there, as a link to it is). A row carries nothing that takes it away (2026-12-11): a slide of the finger uncovers Remove and a tap on it takes the place out, and holding the row opens a small
 * sheet with Remove. No question: a place is saved again with one hold, and both ways are deliberate (feature P1). The rows below glide up to close the gap.
 * Only references and surah names are shown here, never the text of an ayah.
 */
@Composable
fun SavedAyahsScreen(metadata: QuranMetadata, favorites: Set<SavedPassage>, onOpen: (SavedPassage) -> Unit, onRemove: (SavedPassage) -> Unit, onBack: () -> Unit) {
    var asked by remember { mutableStateOf<RemoveAsk?>(null) }
    Box(Modifier.fillMaxSize()) {
        // The rows carry the page margin themselves, so their press wash reaches the edges like the rows of the All surahs page, and what is not a row puts the margin on itself.
        LazyPageScaffold(title = SharedPagesText.savedAyat, onBack = onBack, sidePadding = 0.dp) {
            if (favorites.isEmpty()) {
                item(key = "empty") {
                    EmptyState(LucideIcons.Star, PersonalSavedText.nothingSaved, PersonalSavedText.nothingSavedLine, Modifier.padding(horizontal = Spacing.pageSide))
                }
            }
            items(favorites.sorted(), key = { it.toString() }) { passage ->
                val surah = metadata.surah(passage.surah)
                val place = placeWords(surah, passage)
                Column(rowMotion()) {
                    RemovableRow(word = SharedActionsText.remove, description = PersonalSavedText.removePlace(place), onRemove = { onRemove(passage) }) {
                        PassageRow(surah, passage, onClick = { onOpen(passage) }, onLongClick = { asked = RemoveAsk(placeLine(surah, passage), SharedActionsText.remove, question = null) { onRemove(passage) } }, longClickLabel = PersonalSavedText.removeSaved)
                    }
                }
            }
            if (favorites.isNotEmpty()) item(key = "hint") { QuranText(PersonalSavedText.holdToSave, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.pageSide).padding(top = Spacing.m)) }
        }
        RemoveSheet(asked) { asked = null }
    }
}
