package com.example.quran.core.design.components.pickers

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.design.components.text.QuranText

/**
 * One choice shown as a small picture of itself over its name, so the reader chooses by seeing: the themes of the reader, the looks of the card of an ayah, the views, the line spacings.
 * The picture is a page of [height] that fills the width it is given (the choices of a row share it, give each a weight), in the [background] colour with a hairline of [edge] round it,
 * and [drawing] draws what is on it (nothing on it is text). A picture that is more than a drawing (a background with its backdrop) is a [PreviewFrame].
 */
@Composable
fun PreviewChoice(label: String, selected: Boolean, onClick: () -> Unit, height: Dp, background: Color, edge: Color, modifier: Modifier = Modifier, drawing: DrawScope.() -> Unit) {
    PreviewFrame(label, selected, onClick, height, background, edge, modifier) { Canvas(Modifier.fillMaxSize(), onDraw = drawing) }
}

/**
 * The frame of a [PreviewChoice] with any picture in it: the page, the name under it, and the mark of the chosen one. The name stays in the colours of the page the reader is on, so every
 * name reads. The chosen one has a ring of the accent set outside the page with a gap, so the page itself keeps its size, and its name in the accent. A chosen state in this app is a ring,
 * a tick or an underline, never a wash over the picture (Design/Navigation/settings_Pages.md).
 */
@Composable
fun PreviewFrame(label: String, selected: Boolean, onClick: () -> Unit, height: Dp, background: Color, edge: Color, modifier: Modifier = Modifier, page: @Composable BoxScope.() -> Unit) {
    val colors = QuranTheme.colors
    Column(
        modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        RingedPage(selected, height, background, edge, content = page)
        QuranText(label, QuranTheme.typography.label.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal), color = if (selected) colors.accent else colors.text, textAlign = TextAlign.Center)
    }
}

/** The page of a [PreviewFrame] with the ring of the chosen one round it, for a row of pages too small to carry their names. The caller makes it a choice and gives it its name. */
@Composable
fun RingedPage(selected: Boolean, height: Dp, background: Color, edge: Color, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val accent = QuranTheme.colors.accent
    val ring by animateColorAsState(if (selected) accent else accent.copy(alpha = 0f), motionSpec(Motion.QUICK_MILLIS))
    val shape = RoundedCornerShape(PAGE_RADIUS)
    Box(modifier.fillMaxWidth().border(RING_WIDTH, ring, RoundedCornerShape(PAGE_RADIUS + RING_GAP)).padding(RING_GAP)) {
        Box(Modifier.fillMaxWidth().height(height).clip(shape).background(background).border(HAIRLINE, edge, shape), content = content)
    }
}

private val PAGE_RADIUS = 12.dp
private val RING_WIDTH = 2.dp
private val RING_GAP = 3.dp
