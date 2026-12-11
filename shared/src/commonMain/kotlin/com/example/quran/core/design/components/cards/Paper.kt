package com.example.quran.core.design.components.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.theme.QuranTheme

/**
 * A piece of paper on the page: the surface colour with a hairline edge in the divider colour, cut to [shape]. A card, a bar or a pill that stands out from the page without a shadow is made with this one
 * modifier, so every edge has the same width and colour. [edge] and [edgeWidth] are for the one state that draws the eye to a piece, the gold edge of the card that a jump landed on.
 */
@Composable
fun Modifier.paper(shape: Shape, edge: Color = QuranTheme.colors.divider, edgeWidth: Dp = HAIRLINE): Modifier =
    clip(shape).background(QuranTheme.colors.surface).border(edgeWidth, edge, shape)
