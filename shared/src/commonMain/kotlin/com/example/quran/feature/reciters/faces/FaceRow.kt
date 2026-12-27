package com.example.quran.feature.reciters.faces

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.example.quran.core.audio.Reciter
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.layout.isWideScreen
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PlayerRecitersText

/** How many faces stand side by side: three on a phone, two where large text needs the room for the names, five on a wide window. */
@Composable
internal fun faceColumns(): Int = when {
    isLargeText() -> 2
    isWideScreen() -> 5
    else -> 3
}

/** One line of faces. A line that is not full keeps the empty places, so the faces of every line stand under each other. */
@Composable
internal fun FaceRow(voices: List<Reciter>, columns: Int, chosenId: String, onChoose: (Reciter) -> Unit, onOpen: (Reciter) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        voices.forEach { Face(it, it.id == chosenId, { onChoose(it) }, { onOpen(it) }, Modifier.weight(1f)) }
        repeat(columns - voices.size) { Spacer(Modifier.weight(1f)) }
    }
}

/**
 * One voice: its face in a circle and its name. A tap takes the voice, a long press opens its page. The chosen one carries the ring and a tick, so color is not the only sign.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Face(reciter: Reciter, chosen: Boolean, onChoose: () -> Unit, onOpen: () -> Unit, modifier: Modifier) {
    val colors = QuranTheme.colors
    val ring by animateColorAsState(if (chosen) colors.accent else colors.accent.copy(alpha = 0f), motionSpec(Motion.QUICK_MILLIS))
    Column(
        modifier.clip(RoundedCornerShape(CELL_CORNER))
            .combinedClickable(onLongClickLabel = PlayerRecitersText.openPage(reciter.name), onLongClick = onOpen, onClickLabel = PlayerRecitersText.useThis, onClick = onChoose)
            .semantics(mergeDescendants = true) { role = Role.RadioButton; selected = chosen }
            .padding(vertical = Spacing.s, horizontal = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            val face = min(maxWidth - RING_ROOM * 2, LARGEST_FACE)
            Box(Modifier.border(RING, ring, CircleShape).padding(RING_ROOM)) {
                ReciterPortrait(reciter, face, round = true)
                if (chosen) Box(Modifier.align(Alignment.BottomEnd).size(TICK).background(colors.background, CircleShape).padding(TICK_EDGE).background(colors.accent, CircleShape), Alignment.Center) {
                    LucideIcon(LucideIcons.Check, colors.onAccent, size = TICK_ICON)
                }
            }
        }
        NameText(reciter.name, QuranTheme.typography.label, color = if (chosen) colors.accent else colors.text, textAlign = TextAlign.Center)
    }
}

// The photographs are 200 px wide: larger than this they turn soft on a sharp screen.
private val LARGEST_FACE = 92.dp
private val RING = 2.5.dp
private val RING_ROOM = 5.5.dp
private val CELL_CORNER = 20.dp
private val TICK = 26.dp
private val TICK_EDGE = 2.dp
private val TICK_ICON = 14.dp
