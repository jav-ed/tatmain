package com.example.quran.feature.personal.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.feature.personal.EmptyState
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.RemoveWithConfirm
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.Note

/**
 * The reader's notes on one page (feature P4), in the order of the Quran, with a search over the words, the surah names and the places.
 * A tap on a note opens the reader at its place, and the bin takes it away after a question. Only the reader's own words, names and numbers
 * are shown here, never the text of an ayah.
 */
@Composable
fun NotesScreen(metadata: QuranMetadata, notes: List<Note>, onOpen: (SavedPassage) -> Unit, onDelete: (id: String) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = notes.matching(query, metadata)
    LazyPageScaffold(title = "Notes", onBack = onBack) {
        if (notes.isEmpty()) {
            item(key = "empty") {
                EmptyState(LucideIcons.NotebookPen, "No notes yet", "Hold an ayah while you read and choose Write a note.")
            }
            return@LazyPageScaffold
        }
        item(key = "search") {
            SearchField(value = query, onValueChange = { query = it }, hint = "Search your notes", onGo = {}, modifier = Modifier.padding(bottom = Spacing.l))
        }
        if (shown.isEmpty()) {
            item(key = "none") { QuranText("No note fits that.", QuranTheme.typography.body, color = QuranTheme.colors.textSecondary) }
        }
        items(shown, key = { it.id }) { note ->
            val place = placeOf(note.passage, metadata)
            Column(rowMotion().padding(bottom = Spacing.l)) {
                // The place in gold and the bin on one line, then the reader's words in the voice of the app.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    QuranText(place, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText, modifier = Modifier.weight(1f))
                    RemoveWithConfirm(description = "Delete the note on $place", question = "Delete this note?", onConfirm = { onDelete(note.id) })
                }
                QuranText(
                    text = note.body,
                    style = QuranTheme.typography.entry.copy(fontSize = NOTE_SIZE, lineHeight = NOTE_LINE),
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Open the reader here") { onOpen(note.passage) },
                )
                HairlineDivider(modifier = Modifier.padding(top = Spacing.l))
            }
        }
    }
}

// A note is the reader's own sentence, so it is set in the serif of the app, a little smaller than a line of the main menu.
private val NOTE_SIZE = 19.5.sp
private val NOTE_LINE = 27.sp
