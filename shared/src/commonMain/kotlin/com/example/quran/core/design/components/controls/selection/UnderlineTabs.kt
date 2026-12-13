package com.example.quran.core.design.components.controls.selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.layout.sidewaysScrollFade
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.text.QuranText
import kotlin.math.roundToInt

/**
 * A few names side by side, the chosen one in the ink and underlined in gold, over a hairline: the quiet way to switch between the views of one list (the All surahs page's surah, juz, hizb,
 * page and ruku), where chips would be boxes on boxes. The words stand on the margin of the page like the text under them. The gold line glides to the chosen name at the pace of the app
 * (at once with less motion); where the names do not fit the width, as at a large text size, the row scrolls sideways and fades at the side that has more. [selected] is null where nothing is chosen (the sleep timer of the player while
 * it is off): no name is then underlined.
 */
@Composable
fun UnderlineTabs(labels: List<String>, selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    require(selected == null || selected in labels.indices) { "Tab $selected does not exist, there are ${labels.size}: $labels" }
    val colors = QuranTheme.colors
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Where each name stands in the row, in pixels from the edge where the row begins (the left, and the right when the layout is mirrored, where the first name is on the right), written as the row is laid
    // out: the gold line goes to the one that is chosen. The row is scrolled and the line is placed from that same edge, so one set of numbers serves both ways of reading.
    val starts = remember(labels.size) { mutableStateListOf(*Array(labels.size) { NOT_PLACED }) }
    val widths = remember(labels.size) { mutableStateListOf(*Array(labels.size) { NOT_PLACED }) }
    // The name the line goes to, once it is placed in the row. With none chosen the line has no width.
    val target = selected?.takeIf { starts[it] != NOT_PLACED }
    val start = target?.let { starts[it] } ?: 0f
    val width = target?.let { widths[it] } ?: 0f
    val placed = target != null
    // The first time the line is placed it is put where it belongs and does not glide there from the start of the row; every choice after that glides.
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(placed) { if (placed) settled = true }
    val spec = if (settled) motionSpec<Float>(Motion.STANDARD_MILLIS) else snap()
    val lineStart by animateFloatAsState(start, spec)
    val lineWidth by animateFloatAsState(width, spec)
    val pad = with(density) { TAB_PAD.toPx() }
    val scroll = rememberScrollState()
    // The room the row has, in pixels, so that a name chosen beyond its edge (the row scrolls at a large text size) is brought into view and not left half cut under its line.
    var room by remember { mutableIntStateOf(0) }
    // A font change can move the selected label without changing the selection or the window.
    LaunchedEffect(target, start, width, room, scroll.maxValue, pad) {
        if (target == null || room == 0 || scroll.maxValue == 0 || scroll.maxValue == Int.MAX_VALUE) return@LaunchedEffect
        // The row is pulled back by the room of its first name, so a name is in view while it lies between the scroll plus that room and that plus the room of the row.
        val end = start + width
        when {
            end > scroll.value + pad + room -> scroll.animateScrollTo((end - pad - room).roundToInt(), spec)
            start < scroll.value + pad -> scroll.animateScrollTo((start - pad).roundToInt(), spec)
        }
    }
    Box(modifier.fillMaxWidth().onSizeChanged { room = it.width }) {
        HairlineDivider(Modifier.align(Alignment.BottomStart))
        // The row is a scroll container only where the names do not fit (the maximum is unknown until the first layout, so it starts as one). A row that fits would otherwise say "scrollable" to a
        // screen reader and be the container that a test's scroll-to-this-name acts on, instead of the page that has to move.
        Box(Modifier.fillMaxWidth().sidewaysScrollFade(scroll).horizontalScroll(scroll, enabled = scroll.maxValue > 0)) {
            // The first name is pulled back by its room, so its letters and not its room stand on the margin. The positions are the ones in this row, where the letters of a name begin at its start.
            Row(Modifier.offset(x = -TAB_PAD).selectableGroup()) {
                labels.forEachIndexed { index, label ->
                    Tab(label, chosen = index == selected, onClick = { onSelect(index) }, modifier = Modifier.onGloballyPositioned {
                        // The position in the row is counted from its left; mirrored, the row begins on the right, so it is counted from there.
                        val fromLeft = it.positionInParent().x
                        val rowWidth = checkNotNull(it.parentLayoutCoordinates) { "A tab stands in its row, which has a size." }.size.width
                        starts[index] = if (rtl) rowWidth - fromLeft - it.size.width else fromLeft
                        widths[index] = it.size.width.toFloat()
                    })
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .offset { IntOffset(lineStart.roundToInt(), 0) }
                    .width(with(density) { (lineWidth - 2 * pad).coerceAtLeast(0f).toDp() })
                    .height(LINE_HEIGHT)
                    .clip(CircleShape)
                    .background(colors.ornament),
            )
        }
    }
}

@Composable
private fun Tab(label: String, chosen: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = QuranTheme.colors
    val ink by animateColorAsState(if (chosen) colors.text else colors.textSecondary, motionSpec(Motion.QUICK_MILLIS))
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = TAB_HEIGHT)
            .clip(RoundedCornerShape(TAB_CORNER))
            .selectable(selected = chosen, role = Role.Tab, onClick = onClick)
            .padding(horizontal = TAB_PAD),
        contentAlignment = Alignment.Center,
    ) {
        QuranText(label, QuranTheme.typography.label, color = ink)
    }
}

private val NOT_PLACED = Float.NEGATIVE_INFINITY
private val TAB_PAD = 6.dp
private val TAB_HEIGHT = 44.dp
private val TAB_CORNER = 10.dp
private val LINE_HEIGHT = 2.dp
