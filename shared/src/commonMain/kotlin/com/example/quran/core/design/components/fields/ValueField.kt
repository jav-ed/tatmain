package com.example.quran.core.design.components.fields

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error as fieldError
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDirection
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedActionsText
import com.example.quran.core.language.words.SharedControlsText

/**
 * A one-line field with its name above it, for a value the reader types in (a latitude, a time zone). [hint] shows while the field is empty, [problem] is a sentence under
 * the field that says what is wrong with what was typed, with a visible symbol and a screen reader error. Built on the foundation
 * text field like [SearchField], so the look comes from our theme. A [secret] field (a password) shows dots, asks the keyboard for a password, switches off its guesses and learning, and carries
 * a Show or Hide action at its end so the reader can check what they typed.
 */
@Composable
fun ValueField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    problem: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    secret: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
) {
    val colors = QuranTheme.colors
    var shown by remember { mutableStateOf(false) }
    val typography = QuranTheme.typography
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        QuranText(label, typography.label, Modifier.clearAndSetSemantics { }, color = if (focused) colors.ornamentText else colors.text)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            interactionSource = interaction,
            modifier = Modifier
                .fieldSurface(focused, invalid = problem != null)
                .heightIn(min = Spacing.controlHeight)
                .padding(start = Spacing.l, end = if (secret) Spacing.xs else Spacing.l, top = if (secret) Spacing.xs else Spacing.m, bottom = if (secret) Spacing.xs else Spacing.m)
                .semantics {
                    contentDescription = label
                    if (problem != null) fieldError(problem)
                },
            singleLine = true,
            textStyle = typography.body.copy(color = colors.text, textDirection = if (keyboardType == KeyboardType.Decimal) TextDirection.Ltr else TextDirection.ContentOrLtr),
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else keyboardType, imeAction = imeAction, autoCorrectEnabled = !secret),
            keyboardActions = KeyboardActions(onDone = { onDone() }, onGo = { onDone() }),
            visualTransformation = if (secret && !shown) PasswordVisualTransformation() else VisualTransformation.None,
            decorationBox = { field ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && hint.isNotEmpty()) QuranText(hint, typography.body.copy(textDirection = if (keyboardType == KeyboardType.Decimal) TextDirection.Ltr else TextDirection.ContentOrLtr), color = colors.textSecondary)
                        field()
                    }
                    // Words, not an eye: a single eye recalls the Dajjal, so no eye is drawn anywhere (owner's rule, DESIGN.md).
                    if (secret) {
                        Box(
                            Modifier.heightIn(min = Spacing.touchTarget).clip(ControlStyle.inline).semantics { contentDescription = if (shown) SharedControlsText.hideTyped else SharedControlsText.showTyped }
                                .clickable(role = Role.Button) { shown = !shown }.padding(horizontal = Spacing.m),
                            contentAlignment = Alignment.Center,
                        ) { QuranText(if (shown) SharedActionsText.hide else SharedActionsText.show, typography.label, color = colors.textSecondary) }
                    }
                }
            },
        )
        if (problem != null) {
            Row(
                Modifier.padding(top = Spacing.xs).semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                LucideIcon(LucideIcons.CircleAlert, colors.ornamentText, size = IconSize.inline)
                QuranText(problem, typography.caption.copy(textDirection = TextDirection.ContentOrLtr), color = colors.text)
            }
        }
    }
}
