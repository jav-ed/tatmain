package com.example.quran.core.design.components.controls

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.components.text.QuranText

/**
 * A value with a minus and a plus button, for sizes. [valueText] is what is shown between the buttons. The buttons say "Smaller" and "Larger" to a screen reader and to a test,
 * which fits a size; a value that is not a size says its own words in [decreaseLabel] and [increaseLabel] ("Day earlier", "Day later"), so a page with several steppers has
 * buttons that tell one from another. Where the value changes its length ("-3 min", "+12 min") a [valueWidth] keeps the two buttons where they are, and the figures are of one width; it is a least width, so a value that grows with large text takes the room it needs and is not broken into two lines.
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
    decreaseLabel: String = "Smaller",
    increaseLabel: String = "Larger",
    valueWidth: Dp? = null,
    atStart: Boolean = false,
    atEnd: Boolean = false,
) {
    val typography = QuranTheme.typography
    Row(modifier = modifier.then(if (atStart) Modifier.offset(x = -RING_ROOM) else Modifier), verticalAlignment = Alignment.CenterVertically) {
        RingButton(LucideIcons.Minus, decreaseLabel, onDecrease, enabled = canDecrease)
        if (valueWidth == null) QuranText(valueText, typography.body.copy(textDirection = androidx.compose.ui.text.style.TextDirection.ContentOrLtr), modifier = Modifier.padding(horizontal = Spacing.s))
        else QuranText(valueText, typography.body.copy(fontFeatureSettings = "tnum", textDirection = androidx.compose.ui.text.style.TextDirection.ContentOrLtr), textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = valueWidth))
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
            LucideIcon(icon, if (enabled) colors.text else colors.disabled, size = RING_ICON)
        }
    }
}

/**
 * A thin ring that holds a small symbol: the round mark of the steppers and of the play button of a list row, quiet beside the gold ring of a number. The ring is [ring] (the secondary
 * ink, translucent, unless a state asks for the accent), it is [size] across (30 dp, 44 dp for the listen choices of an ayah) and the symbol is whatever [content] draws, centred in it.
 */
@Composable
fun RingMark(modifier: Modifier = Modifier, ring: Color = QuranTheme.colors.edge, size: Dp = RING_SIZE, content: @Composable () -> Unit) {
    Box(modifier.size(size).border(RING_WIDTH, ring, CircleShape), contentAlignment = Alignment.Center) { content() }
}

private val RING_SIZE = 30.dp
// What a ring button has round its ring: the target is 44 dp across and the ring 30 dp.
private val RING_ROOM = (44.dp - RING_SIZE) / 2
private val RING_WIDTH = 1.5.dp
private val RING_ICON = 16.dp
