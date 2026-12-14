package com.example.quran.core.design.components.fields

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * A field for the reader's own words, over several lines for a note or on one line for a name. The hint shows while the field is empty and also names the field for a
 * screen reader. The value carries the cursor, so a caller that puts the reader's old words in the field can place the cursor after them. Built on the foundation text field so the look comes from our theme, like [SearchField].
 */
@Composable
fun WritingField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    /** One line that ends with the keyboard's Done key, for a short name. Otherwise several lines, with Enter making a new line. */
    singleLine: Boolean = false,
    /** A longer text scrolls inside the field after this many lines, so a pasted text does not push the buttons below it out of reach. */
    maxLines: Int = Int.MAX_VALUE,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        interactionSource = interaction,
        modifier = modifier
            .fieldSurface(focused, paper = colors.background)
            .heightIn(min = if (singleLine) Spacing.controlHeight else 112.dp)
            .padding(horizontal = Spacing.l, vertical = Spacing.m)
            .semantics { contentDescription = hint },
        textStyle = typography.body.copy(color = colors.text, textDirection = TextDirection.ContentOrLtr),
        cursorBrush = SolidColor(colors.accent),
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
        decorationBox = { field ->
            Box(contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                if (value.text.isEmpty()) QuranText(hint, typography.body.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
                field()
            }
        },
    )
}
