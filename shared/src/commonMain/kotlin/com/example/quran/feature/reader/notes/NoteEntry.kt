package com.example.quran.feature.reader.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.fields.WritingField
import com.example.quran.core.design.feedback.rememberTicks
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
            asking -> NoteQuestion(onDelete, onKeep)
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

// The question stands where the two words stood, so the note does not change height when it is asked. "Keep" comes first because the Delete that was tapped stood under it: a second tap in the same
// place (a double tap) keeps the note, and taking it away is a tap of its own further along. The question gives way to the buttons at a large text size instead of pushing them off the sheet.
@Composable
private fun NoteQuestion(onDelete: () -> Unit, onKeep: () -> Unit) {
    val ticks = rememberTicks()
    Row(verticalAlignment = Alignment.CenterVertically) {
        QuranText("Delete this note?", QuranTheme.typography.caption, Modifier.weight(1f, fill = false), color = QuranTheme.colors.textSecondary)
        TextButton("Keep", onKeep)
        TextButton("Delete", {
            ticks.removed()
            onDelete()
        })
    }
}

/** The words of a note in a field in the place where the note stood, the cursor after them so the reader goes on writing from there, and the two ways out. */
@Composable
internal fun NoteChanger(words: TextFieldValue, onWords: (TextFieldValue) -> Unit, onCancel: () -> Unit, onSave: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.padding(top = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        WritingField(value = words, onValueChange = onWords, hint = "Change your note", modifier = Modifier.focusRequester(focus))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
            TextButton("Cancel", onCancel)
            PrimaryButton("Save changes", enabled = words.text.isNotBlank(), onClick = onSave)
        }
    }
}
