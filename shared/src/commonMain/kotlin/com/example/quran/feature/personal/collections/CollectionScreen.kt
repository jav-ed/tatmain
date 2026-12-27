package com.example.quran.feature.personal.collections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.fields.NameEditor
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.rows.places.PassageRow
import com.example.quran.core.design.components.rows.places.placeLine
import com.example.quran.core.design.components.rows.places.placeWords
import com.example.quran.core.design.components.rows.remove.RemovableRow
import com.example.quran.core.design.components.rows.remove.RemovalHost
import com.example.quran.core.design.components.rows.remove.RemoveAsk
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PersonalSavedText
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.AyahCollection

/**
 * One collection (feature P2): its name with a way to rename it and to delete it (after a question), and the places in it in the order of the
 * Quran. A tap on a place opens the reader there. A row carries nothing that takes it away (2026-12-11): a slide of the finger uncovers Remove and a tap on it takes the place out, and holding
 * the row opens a small sheet with Remove, with no question: the place stays saved where it is saved and goes back with one hold. When the collection is not there any more (it was just deleted) the page leaves by itself. Only references and names are shown.
 */
@Composable
fun CollectionScreen(
    metadata: QuranMetadata,
    collection: AyahCollection?,
    onOpen: (SavedPassage) -> Unit,
    onRemove: (SavedPassage) -> Unit,
    onRename: (name: String) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
) {
    if (collection == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    var renaming by rememberSaveable(collection.id) { mutableStateOf(false) }
    var asked by remember { mutableStateOf<RemoveAsk?>(null) }
    RemovalHost(asked, onClose = { asked = null }) {
        // The rows carry the page margin themselves (see SavedAyahsScreen), so what is not a row puts the margin on itself.
        LazyPageScaffold(title = collection.name, onBack = onBack, sidePadding = 0.dp) {
            item(key = "name") {
                if (!renaming) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.pageSide), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                        TextButton(SharedActionsText.rename, { renaming = true })
                        IconSymbolButton(LucideIcons.Trash, PersonalSavedText.deleteCollection, {
                            asked = RemoveAsk(collection.name, SharedActionsText.delete, PersonalSavedText.deleteCollectionAsk, onDelete)
                        })
                    }
                } else {
                    NameEditor(
                        PersonalSavedText.nameOfCollection, PersonalSavedText.saveName,
                        onSave = { onRename(it); renaming = false },
                        modifier = Modifier.padding(horizontal = Spacing.pageSide),
                        initial = collection.name, focused = true, onCancel = { renaming = false },
                    )
                }
            }
            if (collection.passages.isEmpty()) {
                item(key = "empty") {
                    QuranText(
                        PersonalSavedText.emptyCollection,
                        QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr),
                        color = QuranTheme.colors.textSecondary,
                        modifier = Modifier.padding(horizontal = Spacing.pageSide).padding(top = Spacing.l),
                    )
                }
            }
            items(collection.passages, key = { it.toString() }) { passage ->
                val surah = metadata.surah(passage.surah)
                val place = placeWords(surah, passage)
                Column(rowMotion()) {
                    RemovableRow(word = SharedActionsText.remove, description = PersonalSavedText.removePlaceFrom(place, collection.name), onRemove = { onRemove(passage) }) {
                        PassageRow(surah, passage, onClick = { onOpen(passage) }, onLongClick = { asked = RemoveAsk(placeLine(surah, passage), SharedActionsText.remove, question = null) { onRemove(passage) } }, longClickLabel = PersonalSavedText.removeFrom(collection.name))
                    }
                }
            }
        }
    }
}
