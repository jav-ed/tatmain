package com.example.quran.feature.personal.saved

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.feature.personal.EmptyState
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.rows.places.PassageRow
import com.example.quran.core.design.components.rows.places.RowDivider
import com.example.quran.core.design.components.rows.places.placeWords
import com.example.quran.core.design.feedback.rememberTicks
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage

/**
 * The places the reader saved, in the order of the Quran. Each row is an ayah or a run of ayat: the surah, which ayat, and a tap
 * opens the reader there (a run is marked there, as a link to it is). The gold star at the end of a row takes that place out of the
 * saved ayat (feature P1), and the rows below glide up to close the gap. Only references and surah names are shown here, never the text of an ayah.
 */
@Composable
fun SavedAyahsScreen(metadata: QuranMetadata, favorites: Set<SavedPassage>, onOpen: (SavedPassage) -> Unit, onRemove: (SavedPassage) -> Unit, onBack: () -> Unit) {
    val ticks = rememberTicks()
    // The rows carry the page margin themselves, so their press wash reaches the edges like the rows of the All surahs page, and what is not a row puts the margin on itself.
    LazyPageScaffold(title = "Saved ayat", onBack = onBack, sidePadding = 0.dp) {
        if (favorites.isEmpty()) {
            item(key = "empty") {
                EmptyState(LucideIcons.Star, "Nothing saved yet", "Hold an ayah while you read to save it, and it waits for you here.", Modifier.padding(horizontal = Spacing.pageSide))
            }
        }
        items(favorites.sorted(), key = { it.toString() }) { passage ->
            val surah = metadata.surah(passage.surah)
            Column(rowMotion()) {
                PassageRow(surah, passage, onClick = { onOpen(passage) }) {
                    IconSymbolButton(LucideIcons.StarFilled, "Remove ${placeWords(surah, passage)} from saved ayat", {
                        ticks.unsaved()
                        onRemove(passage)
                    }, tint = QuranTheme.colors.ornament)
                }
                RowDivider()
            }
        }
        if (favorites.isNotEmpty()) item(key = "hint") { QuranText("Hold an ayah while you read to save it.", QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.pageSide).padding(top = Spacing.m)) }
    }
}
