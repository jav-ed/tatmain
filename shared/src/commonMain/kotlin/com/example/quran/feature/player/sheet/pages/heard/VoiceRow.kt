package com.example.quran.feature.player.sheet.pages.heard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.rows.SwitchTrack
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.PICTURE_CORNER_OF_SIDE
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PlayerHeardText

/**
 * One voice that is heard or not: its picture, its [name] with what it reads ([reads]), and the switch. The whole row is the target. The one that [speaks] now has the ring; a [quiet] one stands back, because it
 * is off or cannot be heard in this surah.
 */
@Composable
internal fun VoiceRow(name: String, reads: String, on: Boolean, speaks: Boolean, quiet: Boolean, onChange: () -> Unit, picture: @Composable (Dp) -> Unit) {
    val colors = QuranTheme.colors
    val type = QuranTheme.typography
    val ring by animateFloatAsState(if (speaks) 1f else 0f, motionSpec())
    val ringColor = colors.accent
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = { onChange() })
            .then(if (speaks) Modifier.semantics { stateDescription = PlayerHeardText.onNow } else Modifier).heightIn(min = ROW),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Box(Modifier.drawBehind { ring(ringColor.copy(alpha = ringColor.alpha * ring), RING, RING_AIR) }.alpha(if (quiet) QUIET else 1f)) { picture(PICTURE) }
        Column(Modifier.weight(1f)) {
            QuranText(name, type.compactEntry, color = if (quiet) colors.textSecondary else colors.text)
            // The language stands first in its own script; the line itself still runs like the page's own words.
            QuranText(reads, type.caption.copy(textDirection = TextDirection.Ltr), color = colors.textSecondary)
        }
        SwitchTrack(on)
    }
}

/** From the first voice to the second. The room stays when only one is on, so nothing moves under the finger. */
@Composable
internal fun ThenArrow(shown: Boolean) {
    Box(Modifier.size(PICTURE, ARROW), contentAlignment = Alignment.Center) {
        if (shown) LucideIcon(LucideIcons.ChevronDown, QuranTheme.colors.ornamentText, size = ARROW)
    }
}

/** The place of a voice that is not chosen yet: the letters of its language in a dashed frame. */
@Composable
internal fun EmptyPlace(sign: String, side: Dp) {
    val edge = QuranTheme.colors.edge
    Box(Modifier.size(side).drawBehind { ring(edge, 1.dp, (-1).dp, PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))) }, contentAlignment = Alignment.Center) {
        val size = with(LocalDensity.current) { (side * 0.42f).toSp() }
        QuranText(sign, QuranTheme.typography.title.copy(fontSize = size, lineHeight = size), color = QuranTheme.colors.ornamentText)
    }
}

// A frame round a picture with its rounded corners, [air] outside of it (or inside, below zero).
private fun DrawScope.ring(color: Color, width: Dp, air: Dp, dashes: PathEffect? = null) {
    val out = air.toPx() + width.toPx() / 2
    val corner = size.width * PICTURE_CORNER_OF_SIDE + out
    drawRoundRect(color, Offset(-out, -out), Size(size.width + 2 * out, size.height + 2 * out), CornerRadius(corner), Stroke(width.toPx(), pathEffect = dashes))
}

private val PICTURE = 60.dp
private val ROW = 68.dp
private val ARROW = 18.dp
private val RING = 2.dp
private val RING_AIR = 3.dp
private const val QUIET = 0.45f
