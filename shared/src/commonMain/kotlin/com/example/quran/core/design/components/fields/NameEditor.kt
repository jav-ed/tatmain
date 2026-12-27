package com.example.quran.core.design.components.fields

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import com.composeunstyled.TextInput
import com.composeunstyled.UnstyledTextField
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedActionsText

/** The editor owns the selection as well as the text. An explicit request to name something opens the keyboard. */
@Composable
fun NameEditor(
    label: String,
    action: String,
    onSave: (String) -> Unit,
    modifier: Modifier = Modifier,
    initial: String = "",
    focused: Boolean = false,
    onCancel: (() -> Unit)? = null,
) {
    val name = rememberTextFieldState(initialText = initial)
    val interaction = remember { MutableInteractionSource() }
    val editing by interaction.collectIsFocusedAsState()
    val colors = QuranTheme.colors
    val focus = remember { FocusRequester() }
    val manager = LocalFocusManager.current
    LaunchedEffect(focused) { if (focused) focus.requestFocus() }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            QuranText(label, QuranTheme.typography.label, Modifier.clearAndSetSemantics {}, color = QuranTheme.colors.ornamentText)
            UnstyledTextField(
                state = name,
                modifier = Modifier.focusRequester(focus).fieldSurface(editing).heightIn(min = Spacing.controlHeight),
                accessibilityLabel = label,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = QuranTheme.typography.body.copy(textDirection = TextDirection.ContentOrLtr),
                textColor = colors.text,
                cursorBrush = SolidColor(colors.accent),
                selectionColors = TextSelectionColors(colors.accent, colors.highlight),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                interactionSource = interaction,
            ) {
                Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.m), contentAlignment = Alignment.CenterStart) {
                    TextInput(Modifier.fillMaxWidth())
                }
            }
        }
        PrimaryButton(
            action, {
                manager.clearFocus()
                onSave(name.text.toString().trim())
                name.clearText()
            },
            Modifier.fillMaxWidth(), enabled = name.text.isNotBlank(),
            icon = if (initial.isEmpty()) LucideIcons.Plus else LucideIcons.Check,
        )
        if (onCancel != null) TextButton(SharedActionsText.cancel, {
            manager.clearFocus()
            onCancel()
        }, Modifier.fillMaxWidth())
    }
}
