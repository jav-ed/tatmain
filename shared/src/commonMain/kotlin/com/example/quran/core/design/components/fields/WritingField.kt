package com.example.quran.core.design.components.fields

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.text.QuranText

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
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (singleLine) 48.dp else 96.dp)
            .clip(shape)
            .background(colors.background)
            .border(1.dp, colors.edge, shape)
            .padding(horizontal = Spacing.l, vertical = Spacing.m)
            .semantics { contentDescription = hint },
        textStyle = typography.body.copy(color = colors.text, textDirection = TextDirection.ContentOrLtr),
        cursorBrush = SolidColor(colors.accent),
        singleLine = singleLine,
        maxLines = maxLines,
        keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
        decorationBox = { field ->
            Box {
                if (value.text.isEmpty()) QuranText(hint, typography.body.copy(textDirection = TextDirection.ContentOrLtr), color = colors.textSecondary)
                field()
            }
        },
    )
}
