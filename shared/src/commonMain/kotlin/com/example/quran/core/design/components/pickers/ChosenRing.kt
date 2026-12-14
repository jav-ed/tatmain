package com.example.quran.core.design.components.pickers

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme

/**
 * The mark at the end of a row that is one of several answers (the Arabic styles, the ways of counting, the ways to work out the prayer times): a thin ring in the quiet ink that fills with
 * the accent and takes a tick when the row is the chosen one. The colours glide at the pace of the app, and the ring keeps its place and size so nothing moves when the choice changes.
 * A choice of one is a circle. A row that is one of several that can all be on (the collections an ayah is in) passes [ChosenRingSquare] as the [shape], so a choice among many and a choice of one
 * do not look alike.
 */
@Composable
fun ChosenRing(chosen: Boolean, modifier: Modifier = Modifier, shape: Shape = CircleShape) {
    val colors = QuranTheme.colors
    val colorSpec = motionSpec<Color>(Motion.QUICK_MILLIS)
    // The fill starts from the accent without opacity, so it does not pass through a dark grey on its way in.
    val fill by animateColorAsState(if (chosen) colors.accent else colors.accent.copy(alpha = 0f), colorSpec)
    val outline by animateColorAsState(if (chosen) colors.accent else colors.edge, colorSpec)
    val tick by animateFloatAsState(if (chosen) 1f else 0f, motionSpec(Motion.QUICK_MILLIS))
    Box(modifier.size(ChosenRingSize).clip(shape).background(fill).border(ControlStyle.emphasisWidth, outline, shape), contentAlignment = Alignment.Center) {
        LucideIcon(LucideIcons.Check, colors.onAccent, Modifier.alpha(tick), size = TICK_SIZE)
    }
}

/** The shape of the mark of a choice among many: soft corners of 7 dp on the 24 dp of the ring, clearly not a circle. */
val ChosenRingSquare: Shape = RoundedCornerShape(7.dp)

/** The size of the ring, so a row that has no ring at its start can keep the place of one and its text still stands where the others stand. */
val ChosenRingSize = 24.dp
private val TICK_SIZE = 14.dp
