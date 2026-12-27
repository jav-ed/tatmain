package com.example.quran.feature.reader.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.input.TextFieldValue
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.fields.WritingField
import com.example.quran.core.design.components.sheets.FootAction
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.language.words.ReaderNotesText
import com.example.quran.core.language.words.SharedPlacesText
import com.example.quran.core.model.SurahInfo
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.personal.Note
import com.example.quran.feature.reader.sheets.WritingSheet

/**
 * The notes on one ayah or a selected run (feature P4), opened from its actions or from the mark under it. The notes already written stand on the paper of the sheet with a hairline between them, each with two words
 * under it: Change opens its words in a field right where the note stood, and Delete asks first. Under the notes, a part of its own ("Write another note") holds the field for a new one. The sheet stays
 * open after a note is saved, so the reader sees it arrive in the list. What was typed for a new note stays in its field while another note is changed, and that field waits until the change is saved or given
 * up, so neither costs the reader the other's words. The words are kept exactly as typed. [notes] are the ones whose place overlaps this passage; a different original scope is shown before its words.
 */
@Composable
fun NoteSheet(
    surah: SurahInfo,
    passage: SavedPassage,
    notes: List<Note>,
    onAdd: (body: String) -> Unit,
    onEdit: (id: String, body: String) -> Unit,
    onDelete: (id: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    require(surah.number == passage.surah) { "Notes for $passage cannot use the header of surah ${surah.number}" }
    var draft by rememberSaveable(passage, stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    // The note whose words are being changed and the words so far, and the note that is asked about before it is taken away.
    var changing by rememberSaveable(passage) { mutableStateOf<String?>(null) }
    var changed by rememberSaveable(passage, stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var asking by rememberSaveable(passage) { mutableStateOf<String?>(null) }
    // A note that is gone while its change is open (taken away elsewhere) ends the change: no field waits that could not be saved.
    val beingChanged = notes.firstOrNull { it.id == changing }
    val save = {
        onAdd(draft.text)
        draft = TextFieldValue("")
    }
    // Saving the new note is the one action of the sheet; while a note is being changed its own buttons stand with it and the foot is gone.
    val foot = when {
        beingChanged != null -> null
        draft.text.isNotBlank() -> FootAction.Ready(ReaderNotesText.save, save)
        else -> FootAction.Blocked(ReaderNotesText.save, ReaderNotesText.writeFirst)
    }
    WritingSheet(title = ReaderNotesText.title(noteAyahs(passage)), place = "${surah.number}. ${surah.transliteratedName}", onClose = onClose, modifier = modifier, foot = foot) {
        notes.forEachIndexed { index, note ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                if (note.passage != passage) QuranText(
                    ReaderNotesText.appliesTo(noteAyahs(note.passage)),
                    QuranTheme.typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = QuranTheme.colors.textSecondary,
                )
                if (note.id == beingChanged?.id) {
                    NoteChanger(
                        words = changed,
                        onWords = { changed = it },
                        onCancel = {
                            changing = null
                            changed = TextFieldValue("")
                        },
                        onSave = {
                            onEdit(note.id, changed.text)
                            changing = null
                            changed = TextFieldValue("")
                        },
                    )
                } else {
                    NoteEntry(
                        body = note.body,
                        actionsShown = beingChanged == null,
                        asking = asking == note.id,
                        onChange = {
                            asking = null
                            changing = note.id
                            // The cursor stands after the old words, so the reader goes on writing from there.
                            changed = TextFieldValue(note.body, selection = TextRange(note.body.length))
                        },
                        onAsk = { asking = note.id },
                        onKeep = { asking = null },
                        onDelete = {
                            asking = null
                            onDelete(note.id)
                        },
                    )
                }
            }
            if (index < notes.lastIndex) HairlineDivider()
        }
        if (beingChanged != null) return@WritingSheet
        // With no note yet the field stands alone under the title; with notes it is a part of its own, under its own label.
        if (notes.isEmpty()) NewNote(draft) { draft = it } else PageSection(ReaderNotesText.another) { NewNote(draft) { draft = it } }
    }
}

@Composable
private fun NewNote(draft: TextFieldValue, onDraft: (TextFieldValue) -> Unit) {
    WritingField(value = draft, onValueChange = onDraft, hint = ReaderNotesText.writeYours)
}

private fun noteAyahs(passage: SavedPassage): String =
    if (passage.isSingleAyah) SharedPlacesText.ayahInSentence(passage.first.ayah) else SharedPlacesText.ayatInSentence(passage.first.ayah, passage.last.ayah)
