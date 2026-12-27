package com.example.quran.feature.reader.collections

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.fields.NameEditor
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.ReaderActionsText
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.AyahCollection
import com.example.quran.feature.reader.sheets.WritingSheet

/**
 * The collections an ayah, or a run of ayat, can be put in (feature P2), opened from the actions of an ayah or from the bar of a chosen run. Every collection is a row on the paper ([CollectionRow]) with a
 * hairline between them: a tap puts [passage] in it or takes it out, and the name and the mark at the end say which. A new collection is asked for at the end of the list with "New collection", which opens the
 * field for its name ([NameEditor]) and makes a collection that already holds [passage]; with no collection yet the field is there at once. The sheet stays open, so the reader sees each mark change and
 * can put the place in several collections. [where] says the place in words, under the title.
 */
@Composable
fun CollectionSheet(
    where: String,
    passage: SavedPassage,
    collections: List<AyahCollection>,
    onAdd: (AyahCollection) -> Unit,
    onRemove: (AyahCollection) -> Unit,
    onCreate: (name: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var naming by remember { mutableStateOf(false) }
    WritingSheet(title = ReaderActionsText.addToCollection, place = where, onClose = onClose, modifier = modifier) {
        if (collections.isEmpty()) {
            NoWidowText(ReaderActionsText.noCollection, QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr), color = QuranTheme.colors.textSecondary)
            NameEditor(ReaderActionsText.nameCollection, ReaderActionsText.create, onCreate)
            return@WritingSheet
        }
        // The rows and the hairlines between them are one list with no gap of the sheet's own, the rhythm of the rows of a single choice on a page.
        Column {
            collections.forEachIndexed { index, collection ->
                val member = collection.holds(passage)
                CollectionRow(collection, member) { if (member) onRemove(collection) else onAdd(collection) }
                if (index < collections.lastIndex) HairlineDivider()
            }
        }
        if (naming) {
            NameEditor(ReaderActionsText.nameCollection, ReaderActionsText.create, onSave = { name ->
                onCreate(name)
                naming = false
            }, focused = true)
        } else {
            TextButton(ReaderActionsText.newCollection, { naming = true }, atStart = true)
        }
    }
}
