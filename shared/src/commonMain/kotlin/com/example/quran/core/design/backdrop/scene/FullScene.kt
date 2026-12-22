package com.example.quran.core.design.backdrop.scene

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.design.theme.QuranColors

/**
 * These colors for a view that is the scene of [page] itself, with a few words on it: light ink on a dark veil at every hour and in every theme, as the adhan player has it, because the picture and
 * not the paper is the ground. The veil is the lightest one that reads ([over]) and lies only behind the words ([softVeil]). A high contrast theme keeps its own inks and its nearly solid veil.
 */
internal fun QuranColors.onFullScene(page: PageScene): QuranColors {
    if (veil.alpha >= NEARLY_SOLID) return this
    return copy(
        background = Dusk.lake, surface = Dusk.sky, text = Dusk.ink, textSecondary = Dusk.quiet, disabled = Dusk.ink.copy(alpha = .38f),
        accent = Dusk.gold, onAccent = Dusk.lake, ornament = Dusk.gold, ornamentText = Dusk.gold, edge = Dusk.ink.copy(alpha = .6f), divider = Dusk.ink.copy(alpha = .24f),
        highlight = Color.Transparent, veil = Dusk.lake.copy(alpha = .6f), isDark = true,
    ).over(page)
}

/** Lays [veil] behind these words, full where they stand and running out softly above and below them, so the scene is clear everywhere else. */
internal fun Modifier.softVeil(veil: Color, above: Dp = VEIL_RUNS_OUT, below: Dp = VEIL_RUNS_OUT): Modifier = drawBehind {
    val top = above.toPx()
    val bottom = below.toPx()
    val height = size.height + top + bottom
    if (height <= 0f) return@drawBehind
    val clear = veil.copy(alpha = 0f)
    val brush = Brush.verticalGradient(
        0f to if (top > 0f) clear else veil, top / height * HALF to veil.copy(alpha = veil.alpha * HALF), top / height to veil,
        1f - bottom / height to veil, 1f - bottom / height * HALF to veil.copy(alpha = veil.alpha * HALF), 1f to if (bottom > 0f) clear else veil,
        startY = -top, endY = size.height + bottom,
    )
    drawRect(brush, Offset(0f, -top), Size(size.width, height))
}

private const val HALF = .5f
private val VEIL_RUNS_OUT = 88.dp
