package com.example.quran.feature.personal.backup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.TextFieldValue
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.TextButton
import com.example.quran.core.design.components.fields.WritingField
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.personal.RestoreResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Backing up and restoring what the reader owns (feature P10): the saved ayat, highlights, notes, collections and reading goal as one piece of text, with
 * no server and no account. The text can be shared to any app (a notes app, an e-mail to oneself), copied or, where the phone has a file chooser
 * ([files]), kept as a file, and a backup pasted or opened from a file is merged
 * into what the phone has: what it lacks is added, and where both changed the same thing the newer change stays. A bad paste says why it was
 * refused and changes nothing. [summary] says what a backup would hold now. Only places and the reader's own words are in it, never the Quran text.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupScreen(
    summary: String,
    makeBackup: suspend () -> String,
    /** Hands a text to the system's share sheet, or null where the platform has none: the button is then not offered. */
    shareText: ((String) -> Unit)?,
    /** Keeps the backup in a file and reads one back, or null where the platform has no file chooser: the buttons are then not offered. */
    files: BackupFiles?,
    /** The name suggested for the file, asked when the reader saves so the day in it is the day of saving. */
    fileName: () -> String,
    restore: suspend (String) -> RestoreResult,
    onBack: () -> Unit,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val scope = rememberCoroutineScope()
    // The one plain-text clipboard call that every target has in common code, as in the reader.
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (!copied) return@LaunchedEffect
        delay(COPIED_SHOWN_MILLIS)
        copied = false
    }
    var pasted by remember { mutableStateOf(TextFieldValue("")) }
    var message by remember { mutableStateOf<String?>(null) }
    // What happened to the last file the reader saved, shown under the buttons that make a backup.
    var saveNote by remember { mutableStateOf<String?>(null) }

    PageScaffold(title = "Back up and restore", onBack = onBack) {
        // The sections are in the serif of an entry: at the size of the page title the three names stood side by side with the same weight.
        QuranText("Back up", typography.entry, modifier = Modifier.semantics { heading() })
        QuranText(
            "One text holds your saved ayat, highlights, notes, collections and reading goal, and no Quran text. Keep it where you keep important things, like a file in your cloud storage, a notes app or a message to yourself. Anyone who reads it can read your notes.",
            typography.body,
            color = colors.textSecondary,
        )
        QuranText(summary, typography.body)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            if (files != null) PrimaryButton("Save as a file", onClick = {
                scope.launch {
                    saveNote = saveMessage(files.save(fileName(), makeBackup()))
                }
            })
            if (shareText != null) {
                val share: () -> Unit = { scope.launch { shareText(makeBackup()) } }
                // The one main button of the row: saving a file where there is a file chooser, otherwise sharing.
                if (files == null) PrimaryButton("Share my backup", onClick = share) else TextButton("Share my backup", onClick = share)
            }
            // A text button that begins the row stands on the margin (it is pulled back by its room); one that follows another button is not.
            TextButton(if (copied) "Copied" else "Copy my backup", atStart = files == null && shareText == null, onClick = {
                scope.launch {
                    clipboard.setText(AnnotatedString(makeBackup()))
                    copied = true
                }
            })
        }
        saveNote?.let { QuranText(it, typography.body) }
        HairlineDivider()
        QuranText("Bring a backup back", typography.entry, modifier = Modifier.semantics { heading() })
        QuranText(
            "Open a backup file or paste its text here. It is merged with what you have: what you lack is added, and where both changed the same thing the newer change stays, a removal included.",
            typography.body,
            color = colors.textSecondary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s), horizontalAlignment = Alignment.Start) {
            WritingField(value = pasted, onValueChange = {
                pasted = it
                message = null
            }, hint = "Paste your backup here", maxLines = PASTE_FIELD_LINES)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                if (files != null) TextButton("Open a backup file", atStart = true, onClick = {
                    scope.launch {
                        when (val opened = files.open()) {
                            is OpenResult.Opened -> message = restoreMessage(restore(opened.text))
                            OpenResult.Cancelled -> Unit
                            is OpenResult.Failed -> message = opened.reason
                        }
                    }
                })
                TextButton("Paste from the clipboard", atStart = files == null, onClick = {
                    clipboard.getText()?.text?.let {
                        pasted = TextFieldValue(it)
                        message = null
                    }
                })
                PrimaryButton("Restore", enabled = pasted.text.isNotBlank(), onClick = {
                    scope.launch {
                        val result = restore(pasted.text)
                        message = restoreMessage(result)
                        // A backup that was taken in is not needed in the field any more.
                        if (result is RestoreResult.TakenIn) pasted = TextFieldValue("")
                    }
                })
            }
            message?.let { QuranText(it, typography.body) }
        }
    }
}

// A pasted backup can be thousands of lines long: the field shows this many and scrolls inside itself, so the Restore button below it stays in reach.
private const val PASTE_FIELD_LINES = 6

// How long "Copied" stays on the button: long enough to read, and then the button is ready for another copy.
private const val COPIED_SHOWN_MILLIS = 1500L
