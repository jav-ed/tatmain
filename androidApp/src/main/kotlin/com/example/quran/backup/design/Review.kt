package com.example.quran.backup.design

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.quran.backup.*
import com.example.quran.core.design.components.controls.*
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons as Icons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PersonalProtectedText
import com.example.quran.core.language.words.SharedActionsText

@Composable
private fun Secret(label: String, value: String, update: (String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    val c = QuranTheme.colors
    val type = QuranTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        QuranText(label, type.label)
        Row(Modifier.fillMaxWidth().border(1.dp, c.textSecondary, RoundedCornerShape(15.dp))
            .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(value, { if (it.length <= 512) update(it) },
                Modifier.weight(1f).semantics { contentDescription = label; password() }.padding(vertical = 14.dp),
                textStyle = type.body.copy(color = c.text), cursorBrush = SolidColor(c.accent),
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation())
            TextButton(if (show) SharedActionsText.hide else SharedActionsText.show, { show = !show })
        }
    }
}

@Composable
internal fun Password(s: BackupSession, save: (String) -> Unit) {
    val creating = s.stage == Stage.Protect
    // Passwords are never saved in the activity state, logs or backup preferences.
    var first by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    Folio()
    Title(if (creating) PersonalProtectedText.choosePassword else PersonalProtectedText.unlockYours)
    if (creating) Copy(PersonalProtectedText.passwordLine)
    Secret(PersonalProtectedText.password, first) { first = it }
    if (creating) {
        Secret(PersonalProtectedText.repeatPassword, repeat) { repeat = it }
        if (repeat.isNotEmpty() && first != repeat) Copy(PersonalProtectedText.noMatch)
        Copy(PersonalProtectedText.keepSafe)
        PrimaryButton(PersonalProtectedText.chooseWhere, { s.create(first, save) }, Modifier.fillMaxWidth(),
            first.isNotBlank() && first.length >= 12 && first == repeat, Icons.Folder)
    } else {
        Copy(PersonalProtectedText.reviewFirst)
        PrimaryButton(PersonalProtectedText.preview, { s.unlock(first) }, Modifier.fillMaxWidth(), first.isNotBlank(), Icons.KeyRound)
        TextButton(PersonalProtectedText.otherFile, { s.go(Stage.Open) })
    }
}

@Composable
internal fun Positions(s: BackupSession) {
    Passage()
    Title(PersonalProtectedText.twoPositions)
    Copy(PersonalProtectedText.whereResume, true)
    Column {
        fun choose(useFile: Boolean) {
            s.resumeBackup = useFile
            s.selected = if (useFile) s.selected + Group.Position else s.selected - Group.Position
        }
        Choice(Icons.BookOpenText, s.label(checkNotNull(s.local?.position)), "On this phone", !s.resumeBackup, true) { choose(false) }
        HairlineDivider()
        Choice(Icons.BookOpenText, s.label(checkNotNull(s.incoming?.position)), "In the backup", s.resumeBackup, true) { choose(true) }
    }
    Copy(PersonalProtectedText.wontChange)
    PrimaryButton(PersonalProtectedText.review, { s.go(Stage.Review) }, Modifier.fillMaxWidth())
}

@Composable
internal fun Review(s: BackupSession) {
    val file = checkNotNull(s.incoming)
    Horizon(PersonalProtectedText.opened, stamp(file.created), clock(file.created))
    QuranText(PersonalProtectedText.whatChanges, QuranTheme.typography.entry)
    Copy(PersonalProtectedText.mergeLine)
    Selection(s, file, true)
    if (Group.Places in s.selected) {
        val places = checkNotNull(file.places)
        places.active?.let { Copy(PersonalProtectedText.usesPlace(places.saved[it].label)) }
    } else if (Group.Settings in s.selected) {
        Copy(PersonalProtectedText.usesPhonePlace)
    }
    PrimaryButton(PersonalProtectedText.restoreSelected, s::confirm, Modifier.fillMaxWidth(), s.selected.isNotEmpty(), Icons.FileCheck)
    TextButton(SharedActionsText.cancel, { s.go(Stage.Home) })
}
