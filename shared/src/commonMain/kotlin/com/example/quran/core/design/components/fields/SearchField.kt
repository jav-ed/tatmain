package com.example.quran.core.design.components.fields

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedControlsText

/**
 * The caller owns the query so a recent search can replace it without a second copy in the field.
 * Supply [onGo] for a destination. Live filters use Done to dismiss the keyboard.
 */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    onGo: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** What is shown in place of [hint] at the larger text sizes, where the whole sentence would wrap into a tall box; a screen reader still says [hint]. */
    shortHint: String? = null,
) {
    val colors = QuranTheme.colors
    val focus = LocalFocusManager.current
    val typography = QuranTheme.typography
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        interactionSource = interaction,
        modifier = modifier
            .fieldSurface(focused)
            .heightIn(min = Spacing.controlHeight)
            .padding(start = Spacing.l, end = if (value.isEmpty()) Spacing.l else Spacing.xs)
            .semantics { contentDescription = hint },
        singleLine = true,
        textStyle = typography.body.copy(
            color = colors.text,
            textDirection = TextDirection.ContentOrLtr,
            textAlign = if (LocalLayoutDirection.current == LayoutDirection.Rtl) TextAlign.Right else TextAlign.Start,
        ),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(imeAction = if (onGo == null) ImeAction.Done else ImeAction.Go),
        // Filtering happens as the reader types. A field without a destination should put away the keyboard.
        keyboardActions = if (onGo == null) KeyboardActions(onDone = { focus.clearFocus() })
        else KeyboardActions(onGo = { onGo() }),
        decorationBox = { field ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                LucideIcon(LucideIcons.Search, if (focused) colors.ornamentText else colors.textSecondary, size = IconSize.regular)
                Box(Modifier.weight(1f).padding(vertical = Spacing.m), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Hint(hint, shortHint)
                    field()
                }
                if (value.isNotEmpty()) {
                    Box(
                        Modifier.size(Spacing.touchTarget).clip(CircleShape)
                            .semantics { contentDescription = SharedControlsText.clearTyped }
                            .clickable(role = Role.Button) { onValueChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.size(26.dp).background(colors.highlight, CircleShape), contentAlignment = Alignment.Center) {
                            LucideIcon(LucideIcons.X, colors.text, size = IconSize.small)
                        }
                    }
                }
            }
        },
    )
}

/**
 * The [SearchField] as a button: it looks like the field and says the same, and a tap opens a search that has a field of its own (the All surahs page), so nothing is typed here.
 */
@Composable
fun SearchDoor(hint: String, onClick: () -> Unit, modifier: Modifier = Modifier, shortHint: String? = null) {
    val colors = QuranTheme.colors
    Row(
        modifier = modifier
            .fieldSurface().heightIn(min = Spacing.controlHeight)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.m)
            .semantics { contentDescription = hint },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        LucideIcon(LucideIcons.Search, colors.textSecondary, size = IconSize.regular)
        Hint(hint, shortHint)
    }
}

@Composable
private fun Hint(hint: String, shortHint: String?) {
    val shown = if (shortHint != null && isLargeText()) shortHint else hint
    // Give the hint the same text column and paragraph direction as the empty editor.
    QuranText(shown, QuranTheme.typography.body, Modifier.fillMaxWidth(), color = QuranTheme.colors.textSecondary)
}
