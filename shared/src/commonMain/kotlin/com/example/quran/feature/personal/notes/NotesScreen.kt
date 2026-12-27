package com.example.quran.feature.personal.notes

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.pages.LazyPageScaffold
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
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.personal.Note
import com.example.quran.feature.personal.EmptyState

/**
 * The reader's notes on one page (feature P4), in the order of the Quran, with a search over the words, the surah names and the places.
 * A tap on a note opens the reader at its place. A note carries nothing that takes it away (2026-12-11): a slide of the finger uncovers Delete, and a tap on it or a hold on the note asks
 * "Delete this note?" at once, so nothing the reader wrote goes without the question. Only the reader's own words, names and numbers are shown here, never the text of an ayah.
 */
@Composable
fun NotesScreen(metadata: QuranMetadata, notes: List<Note>, onOpen: (SavedPassage) -> Unit, onDelete: (id: String) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var asked by remember { mutableStateOf<RemoveAsk?>(null) }
    val shown = notes.matching(query, metadata)
    // The rows carry the page margin themselves, so a slid row reaches the edge of the screen, and what is not a row puts the margin on itself.
    val margin = Modifier.padding(horizontal = Spacing.pageSide)
    RemovalHost(asked, onClose = { asked = null }) {
        LazyPageScaffold(title = SharedPagesText.notes, onBack = onBack, sidePadding = 0.dp) {
            if (notes.isEmpty()) {
                item(key = "empty") {
                    EmptyState(LucideIcons.NotebookPen, PersonalSavedText.noNotes, PersonalSavedText.noNotesLine, margin)
                }
                return@LazyPageScaffold
            }
            item(key = "search") {
                SearchField(value = query, onValueChange = { query = it }, hint = PersonalSavedText.searchNotes, modifier = margin.padding(bottom = Spacing.l))
            }
            if (shown.isEmpty()) {
                item(key = "none") { QuranText(PersonalSavedText.noNoteFits, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary, modifier = margin) }
            }
            items(shown, key = { it.id }) { note ->
                val place = placeOf(note.passage, metadata)
                val ask = RemoveAsk(place, SharedActionsText.delete, PersonalSavedText.deleteNoteAsk) { onDelete(note.id) }
                Column(rowMotion()) {
                    RemovableRow(word = SharedActionsText.delete, description = PersonalSavedText.deleteNoteOn(place), onRemove = { asked = ask }) {
                        // The whole row is one target, its room and its rule included: a tap opens the reader at its place, a hold offers Delete.
                        Column(
                            Modifier.fillMaxWidth().combinedClickable(
                                role = Role.Button,
                                onClickLabel = PersonalSavedText.openHere,
                                onClick = { onOpen(note.passage) },
                                onLongClickLabel = PersonalSavedText.deleteNote,
                                onLongClick = { asked = ask },
                            ),
                        ) {
                            // The place in gold, then the reader's words in the voice of the app.
                            Column(margin, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                QuranText(place, QuranTheme.typography.label, color = QuranTheme.colors.ornamentText)
                                QuranText(note.body, QuranTheme.typography.entry.copy(fontSize = NOTE_SIZE, lineHeight = NOTE_LINE, textDirection = TextDirection.ContentOrLtr))
                            }
                            HairlineDivider(modifier = margin.padding(vertical = Spacing.l))
                        }
                    }
                }
            }
        }
    }
}

// A note is the reader's own sentence, so it is set in the serif of the app, a little smaller than a line of the main menu.
private val NOTE_SIZE = 19.5.sp
private val NOTE_LINE = 27.sp
