package com.example.quran.core.design.components.rows.remove

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A row of the reader's own things (a note, a saved ayah, a place in a collection) with nothing on it that takes it away: the list carries only content (2026-12-11).
 * A slide of the finger toward the start of the line moves the row aside and uncovers [word] (Delete, Remove) at the end of it, and a tap on that calls [onRemove] (the page decides whether a question comes first); a tap on the row while it
 * is aside closes it. Holding a row is the other way, shown by the page ([RemoveSheet]), because a swipe alone is hidden from many readers and a desktop has no swipe. For a screen reader
 * the row carries [description] as an action of its own ("Delete the note on Al-Baqara · ayah 34"), so nothing depends on the gesture.
 */
@Composable
fun RemovableRow(word: String, description: String, onRemove: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = QuranTheme.colors
    // The row moves toward the start of the line, which is the left in a line read from the left and the right in one read from the right.
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val reveal = with(LocalDensity.current) { REVEAL.toPx() }
    val fling = with(LocalDensity.current) { FLING.toPx() }
    val spec = motionSpec<Float>()
    val scope = rememberCoroutineScope()
    // How far the row is moved aside, 0 at rest and [reveal] when the word is uncovered.
    var open by remember { mutableFloatStateOf(0f) }
    val drag = rememberDraggableState { delta -> open = (open - delta * direction).coerceIn(0f, reveal) }
    Box(
        modifier.fillMaxWidth().clipToBounds().semantics(mergeDescendants = true) { customActions = listOf(CustomAccessibilityAction(description) { onRemove(); true }) },
    ) {
        if (open > 0f) {
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                Box(
                    Modifier.width(REVEAL).fillMaxHeight().clickable(role = Role.Button, onClickLabel = description) {
                        scope.launch { animate(open, 0f, animationSpec = spec) { value, _ -> open = value } }
                        onRemove()
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    QuranText(word, QuranTheme.typography.label, color = colors.text, modifier = Modifier.padding(end = Spacing.s))
                }
            }
        }
        Box(
            Modifier
                // offset already mirrors its horizontal displacement in RTL.
                .offset { IntOffset(-open.roundToInt(), 0) }
                .background(colors.background)
                .draggable(drag, Orientation.Horizontal, onDragStopped = { velocity ->
                    // A quick flick decides by its way, a slow slide by how far the row went.
                    val toward = velocity * direction
                    val target = when {
                        toward < -fling -> reveal
                        toward > fling -> 0f
                        open > reveal / 2 -> reveal
                        else -> 0f
                    }
                    animate(open, target, animationSpec = spec) { value, _ -> open = value }
                }),
        ) {
            content()
            // While the word is uncovered the row is not a button for its place: a tap anywhere on it puts it back.
            if (open > 0f) {
                Box(
                    Modifier.matchParentSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        scope.launch { animate(open, 0f, animationSpec = spec) { value, _ -> open = value } }
                    },
                )
            }
        }
    }
}

// How much of the row's end the word takes when uncovered, and how fast a flick must be (dp per second) to decide the way on its own.
private val REVEAL = 96.dp
private val FLING = 400.dp
