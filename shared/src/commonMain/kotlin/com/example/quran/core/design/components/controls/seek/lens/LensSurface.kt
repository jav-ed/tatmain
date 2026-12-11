package com.example.quran.core.design.components.controls.seek.lens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.backdrop.CircleLattice
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/** The dark glass of the lens: the gradient of the hero colors, the faint circle lattice and a thin gold frame, with [content] on top of them. The caller gives the shape and the size. */
@Composable
internal fun LensSurface(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val colors = QuranTheme.colors
    Box(modifier.background(Brush.linearGradient(listOf(colors.hero, colors.heroDeep)))) {
        CircleLattice(colors.heroOrnament.copy(alpha = LATTICE_ALPHA), Modifier.matchParentSize())
        Box(Modifier.matchParentSize().padding(Spacing.s).border(1.dp, colors.heroOrnament.copy(alpha = FRAME_ALPHA), RoundedCornerShape(12.dp)))
        content()
    }
}

private const val LATTICE_ALPHA = 0.16f
private const val FRAME_ALPHA = 0.38f
