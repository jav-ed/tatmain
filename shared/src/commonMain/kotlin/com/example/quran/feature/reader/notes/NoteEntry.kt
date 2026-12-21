package com.example.quran.feature.reader.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.RemovalQuestion
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.fields.WritingField
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * One note on the sheet: its words on the paper and under them what can be done with it, which is two words on the margin ([NoteActions]) or, after Delete, the question before it is taken away.
 * [actionsShown] is false while another note is being changed, so the reader can only finish that change and nothing is lost to a second one.
 */
@Composable
internal fun NoteEntry(
    body: String,
    actionsShown: Boolean,
    asking: Boolean,
    onChange: () -> Unit,
    onAsk: () -> Unit,
    onKeep: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(Modifier.padding(top = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        // The reader's own words are set so that no word stands alone on the last line; the note itself is kept as typed.
        NoWidowText(body, QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr))
        when {
            !actionsShown -> Unit
            asking -> RemovalQuestion("Delete this note?", "Delete", onKeep, onDelete)
            else -> NoteActions(onChange, onAsk)
        }
    }
}

@Composable
private fun NoteActions(onChange: () -> Unit, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton("Change", onChange, atStart = true)
        // Several notes can stand on the sheet, so a screen reader is told which one the word takes away.
        TextButton("Delete", onDelete, Modifier.semantics { contentDescription = "Delete this note" })
    }
}

/** The words of a note in a field in the place where the note stood, the cursor after them so the reader goes on writing from there, and the two ways out. */
@Composable
internal fun NoteChanger(words: TextFieldValue, onWords: (TextFieldValue) -> Unit, onCancel: () -> Unit, onSave: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.padding(top = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        WritingField(value = words, onValueChange = onWords, hint = "Change your note", modifier = Modifier.focusRequester(focus))
        FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            TextButton("Cancel", onCancel)
            PrimaryButton("Save changes", enabled = words.text.isNotBlank(), onClick = onSave)
        }
    }
}
