package com.example.quran.core.design.components.controls.selection

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.composeunstyled.Tab
import com.composeunstyled.TabList
import com.composeunstyled.UnstyledTabGroup
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** One selected item, with a layout supplied by the caller. Optional or action-triggering choices use UnderlineTabs. */
@Composable
internal fun <T> TabGroup(
    choices: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    stacked: Boolean,
    shape: Shape,
    layout: @Composable (cell: @Composable (T, Modifier) -> Unit) -> Unit,
    content: @Composable (T, Boolean) -> Unit,
) {
    require(selected in choices && choices.distinct().size == choices.size) {
        "Expected a unique set of tabs containing $selected, got $choices"
    }
    val mirrored = !stacked && LocalLayoutDirection.current == LayoutDirection.Rtl
    val requesters = remember(choices) { choices.map { FocusRequester() } }
    UnstyledTabGroup(selected, { if (it != selected) onSelect(it) }, choices) {
        TabList(orientation = if (stacked) Orientation.Vertical else Orientation.Horizontal) {
            layout { choice, placement ->
                val index = choices.indexOf(choice)
                var focused by remember(choice) { mutableStateOf(false) }
                val keyboard = LocalInputModeManager.current.inputMode == InputMode.Keyboard
                val ring = if (keyboard && focused) {
                    Modifier.border(ControlStyle.emphasisWidth, QuranTheme.colors.text, shape)
                } else Modifier
                Tab(
                    key = choice, indication = LocalIndication.current, contentAlignment = Alignment.Center,
                    modifier = placement.sizeIn(minWidth = Spacing.touchTarget, minHeight = Spacing.touchTarget)
                        .focusRequester(requesters[index])
                        .onFocusChanged { focused = it.isFocused }
                        .then(ring)
                        .onPreviewKeyEvent { event ->
                            // Unstyled 2.11 moves by list index. Mirror only horizontal arrows so Home and End stay logical.
                            if (!mirrored) return@onPreviewKeyEvent false
                            val step = when (event.key) {
                                Key.DirectionLeft -> 1
                                Key.DirectionRight -> -1
                                else -> return@onPreviewKeyEvent false
                            }
                            if (event.type == KeyEventType.KeyDown) {
                                requesters[(index + step + choices.size) % choices.size].requestFocus()
                            }
                            true
                        },
                ) { content(choice, choice == selected) }
            }
        }
    }
}
