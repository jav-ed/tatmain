package com.example.quran.core.design.components.fields

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.quran.core.design.components.controls.PrimaryButton
import com.example.quran.core.design.layout.Spacing

/**
 * A name to type on one line and a button that makes the thing (a new collection, feature P2). The button is dimmed while the name is blank,
 * [onCreate] gets the name without the spaces around it, and the field is empty again after it.
 */
@Composable
fun CreateRow(hint: String, onCreate: (name: String) -> Unit, modifier: Modifier = Modifier, button: String = "Create") {
    var name by rememberSaveable { mutableStateOf("") }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        WritingField(
            value = TextFieldValue(name, selection = TextRange(name.length)),
            onValueChange = { name = it.text },
            hint = hint,
            modifier = Modifier.weight(1f),
            singleLine = true,
        )
        PrimaryButton(label = button, enabled = name.isNotBlank(), onClick = {
            onCreate(name.trim())
            name = ""
        })
    }
}
