package com.example.quran.core.design.components.controls

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.components.controls.buttons.SYMBOL_BUTTON_SIZE
import com.example.quran.core.design.components.controls.buttons.SymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SharedControlsText

/** Keep pairs of related rows aligned even when only one has a long label or month name. */
@Composable
fun StepperRow(
    label: String,
    valueText: String,
    valueWidth: Dp,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    canDecrease: Boolean,
    canIncrease: Boolean,
    modifier: Modifier = Modifier,
    decreaseLabel: String = SharedControlsText.smaller,
    increaseLabel: String = SharedControlsText.larger,
    labelStyle: TextStyle = QuranTheme.typography.body,
    minInlineWidth: Dp = Spacing.narrowScreenBelow - Spacing.pageSide * 2,
) {
    BoxWithConstraints(modifier.fillMaxWidth().semantics { isTraversalGroup = true }, contentAlignment = Alignment.CenterStart) {
        val stacked = maxWidth < minInlineWidth * LocalDensity.current.fontScale
        val controls: @Composable () -> Unit = {
            Stepper(
                valueText, onDecrease, onIncrease, canDecrease, canIncrease,
                decreaseLabel = decreaseLabel, increaseLabel = increaseLabel, valueWidth = valueWidth,
                atStart = stacked, atEnd = !stacked,
            )
        }
        if (stacked) {
            Column(Modifier.fillMaxWidth().padding(vertical = Spacing.s), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                QuranText(label, labelStyle)
                controls()
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                QuranText(label, labelStyle, Modifier.weight(1f))
                controls()
            }
        }
    }
}

/**
 * A value with a minus and a plus button, for sizes. [valueText] is what is shown between the buttons. The buttons say "Smaller" and "Larger" to a screen reader and to a test,
 * which fits a size; a value that is not a size says its own words in [decreaseLabel] and [increaseLabel] ("Day earlier", "Day later"), so a page with several steppers has
 * buttons that tell one from another. Where the value changes its length ("-3 min", "+12 min"), [valueWidth] sets a minimum width and the figures are of one width.
 * A longer value can grow until it reaches the buttons, then it wraps.
 * Where the stepper begins a line, [atStart] pulls it back by the room of its ring (the ring is smaller than the 44 dp target), so the ring and not its room stands on the margin of the page,
 * as [TextButton] does with its letters. Where it ends a row, [atEnd] hands back the room of the last ring on the other side, so the ring ends where the hairline of the row ends.
 */
@Composable
fun Stepper(
    valueText: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    canDecrease: Boolean,
    canIncrease: Boolean,
    modifier: Modifier = Modifier,
    decreaseLabel: String = SharedControlsText.smaller,
    increaseLabel: String = SharedControlsText.larger,
    valueWidth: Dp? = null,
    atStart: Boolean = false,
    atEnd: Boolean = false,
) {
    val typography = QuranTheme.typography
    Row(modifier = modifier.then(if (atStart) Modifier.offset(x = -RING_ROOM) else Modifier), verticalAlignment = Alignment.CenterVertically) {
        RingButton(LucideIcons.Minus, decreaseLabel, onDecrease, enabled = canDecrease)
        // Measure both buttons first. A long value may wrap, but it must never take the plus button's space.
        val value = Modifier.weight(1f, fill = false)
        val style = typography.body.copy(textDirection = TextDirection.ContentOrLtr)
        if (valueWidth == null) QuranText(valueText, style, value.padding(horizontal = Spacing.s), textAlign = TextAlign.Center)
        else QuranText(valueText, style.copy(fontFeatureSettings = "tnum"), value.widthIn(min = valueWidth), textAlign = TextAlign.Center)
        RingButton(LucideIcons.Plus, increaseLabel, onIncrease, atEnd = atEnd, enabled = canIncrease)
    }
}

/**
 * A symbol in a thin ring that is a button: the buttons of the steppers, and the small actions that stand at the end of a line (put this one up, take that one away). The ring is smaller
 * than the target, like the other round marks of the app: the touch area stays the 44 dp of a symbol button (the room round the ring that [atEnd] hands back is empty). [description] is what a screen reader and a test call it.
 */
@Composable
fun RingButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, atEnd: Boolean = false, enabled: Boolean = true) {
    // Where the button ends a line, the room round its ring on the end side is handed back (the ring does not use it), so the ring ends on the margin of the page where the hairline of the row ends.
    // placeRelative so that in a mirrored layout the room that hangs out is the one at the left end, where the row ends then (place would hang it into the value).
    val end = if (atEnd) Modifier.layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width - RING_ROOM.roundToPx(), placeable.height) { placeable.placeRelative(0, 0) }
    } else Modifier
    val colors = QuranTheme.colors
    SymbolButton(description = description, onClick = onClick, modifier = modifier.then(end), enabled = enabled) {
        RingMark(ring = if (enabled) colors.edge else colors.divider) {
            LucideIcon(icon, if (enabled) colors.text else colors.disabled, size = IconSize.small)
        }
    }
}

/**
 * A thin ring that holds a small symbol: the round mark of the steppers and of the play button of a list row, quiet beside the gold ring of a number. The ring is [ring] (the secondary
 * ink, translucent, unless a state asks for the accent), it is [size] across (30 dp, 44 dp for the listen choices of an ayah) and the symbol is whatever [content] draws, centred in it.
 */
@Composable
fun RingMark(modifier: Modifier = Modifier, ring: Color = QuranTheme.colors.edge, size: Dp = ControlStyle.ringSize, content: @Composable () -> Unit) {
    Box(modifier.size(size).border(ControlStyle.emphasisWidth, ring, CircleShape), contentAlignment = Alignment.Center) { content() }
}

// Keep the visible edge aligned when the button target or the mark changes size.
private val RING_ROOM = (SYMBOL_BUTTON_SIZE - ControlStyle.ringSize) / 2
