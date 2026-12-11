package com.example.quran.feature.reader.collections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.components.fields.WritingField
import com.example.quran.core.design.layout.Spacing

/**
 * The name of a new collection and the button that makes it, in one row: the shared [com.example.quran.core.design.components.fields.CreateRow] with one addition. With [focused] the cursor is in the field as it
 * opens, so a reader who asked for a new collection types at once; a sheet that opens on this field (no collection yet) does not take the keyboard while it slides up. The button is dimmed while the name is
 * blank, and [onCreate] gets the name without the spaces around it.
 */
@Composable
internal fun NewCollectionField(onCreate: (name: String) -> Unit, focused: Boolean) {
    var name by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    if (focused) LaunchedEffect(Unit) { focus.requestFocus() }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        WritingField(
            value = TextFieldValue(name, selection = TextRange(name.length)),
            onValueChange = { name = it.text },
            hint = "Name a new collection",
            modifier = Modifier.weight(1f).focusRequester(focus),
            singleLine = true,
        )
        PrimaryButton(label = "Create", enabled = name.isNotBlank(), onClick = {
            onCreate(name.trim())
            name = ""
        })
    }
}
