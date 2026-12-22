package com.example.quran.core.design.components.cards.stage

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme

/**
 * The deep ground a page sets its one subject on (the voice of the reciters pages, the emblem of a topic of duas): the dark glass of the theme with fine golden rings that go out from the subject, as a
 * voice does. [middle] is the middle of the subject and [radius] its half width, both as the page lays them out, so the first ring always stands clear of it. The rings fade out on the side the words are
 * on ([wordsAt], a direction from the subject), so no line runs behind a letter.
 */
@Composable
fun Modifier.stage(middle: (Size) -> Offset, radius: Float, wordsAt: Offset): Modifier {
    val colors = QuranTheme.colors
    return clip(STAGE_SHAPE).drawBehind {
        val at = middle(size)
        drawRect(Brush.radialGradient(listOf(colors.hero, colors.heroDeep), at, size.maxDimension * GLOW_REACH))
        val gold = Brush.linearGradient(listOf(colors.heroOrnament, colors.heroOrnament.copy(alpha = 0f)), at, at + wordsAt * (radius * FADED_AT))
        RINGS.forEachIndexed { index, reach ->
            drawCircle(gold, radius * reach, at, alpha = FIRST_RING_ALPHA / (index + 1), style = Stroke(RING_WIDTH.toPx()))
        }
    }
}

/** The corners of a stage, for a press that must stay inside them. */
val STAGE_SHAPE = RoundedCornerShape(24.dp)
private const val GLOW_REACH = 0.85f
private const val FADED_AT = 1.35f // in half widths of the subject
private const val FIRST_RING_ALPHA = 0.5f
private val RING_WIDTH = 1.dp
private val RINGS = listOf(1.14f, 1.48f, 1.92f, 2.46f, 3.1f) // in half widths of the subject
