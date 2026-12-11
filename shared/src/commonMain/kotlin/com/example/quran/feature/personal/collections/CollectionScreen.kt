package com.example.quran.feature.personal.collections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.RemoveWithConfirm
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.fields.WritingField
import com.example.quran.core.design.components.rows.places.PassageRow
import com.example.quran.core.design.components.rows.places.RowDivider
import com.example.quran.core.design.components.rows.places.placeWords
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.AyahCollection

/**
 * One collection (feature P2): its name with a way to rename it and to delete it (after a question), and the places in it in the order of the
 * Quran. A tap on a place opens the reader there, the cross at the end of a row takes that place out of the collection and leaves it saved
 * where it is saved. When the collection is not there any more (it was just deleted) the page leaves by itself. Only references and names are shown.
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
    // Null while the name is not being changed.
    var renaming by remember { mutableStateOf<TextFieldValue?>(null) }
    // The rows carry the page margin themselves (see SavedAyahsScreen), so what is not a row puts the margin on itself.
    LazyPageScaffold(title = collection.name, onBack = onBack, sidePadding = 0.dp) {
        item(key = "name") {
            val field = renaming
            if (field == null) {
                Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.pageSide), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                    TextButton("Rename", { renaming = TextFieldValue(collection.name, selection = TextRange(collection.name.length)) })
                    RemoveWithConfirm(description = "Delete this collection", question = "Delete this collection?", onConfirm = onDelete)
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.pageSide), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    WritingField(value = field, onValueChange = { renaming = it }, hint = "Name of the collection", modifier = Modifier.weight(1f), singleLine = true)
                    PrimaryButton(label = "Save name", enabled = field.text.isNotBlank(), onClick = {
                        onRename(field.text.trim())
                        renaming = null
                    })
                    TextButton("Cancel", { renaming = null })
                }
            }
        }
        if (collection.passages.isEmpty()) {
            item(key = "empty") {
                QuranText(
                    "Nothing in this collection yet. Hold an ayah while you read and choose Add to a collection.",
                    QuranTheme.typography.body,
                    color = QuranTheme.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = Spacing.pageSide).padding(top = Spacing.l),
                )
            }
        }
        items(collection.passages, key = { it.toString() }) { passage ->
            val surah = metadata.surah(passage.surah)
            Column(rowMotion()) {
                PassageRow(surah, passage, onClick = { onOpen(passage) }) {
                    IconSymbolButton(LucideIcons.X, "Remove ${placeWords(surah, passage)} from ${collection.name}", { onRemove(passage) })
                }
                RowDivider()
            }
        }
    }
}
