package com.example.quran.feature.reader.share

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.pickers.PictureGrid
import com.example.quran.core.design.components.pickers.PreviewChoice

/**
 * The looks of the card of an ayah (feature P9) side by side, each as a small card drawn in its own colours, so the reader sees the look before choosing it: the ornament, two lines of Arabic, the hairline,
 * two of translation and the reference, laid out as the card is. The chosen one has the ring and the name in the accent, like the themes of the reader ([PreviewChoice]).
 */
@Composable
internal fun LookChoices(look: CardLook, onLook: (CardLook) -> Unit, modifier: Modifier = Modifier) {
    PictureGrid(CardLook.entries, CardLook.entries.size, modifier.fillMaxWidth(), largeColumns = 2) { option, cell ->
        PreviewChoice(option.label, option == look, { onLook(option) }, LOOK_HEIGHT, option.background, option.text.copy(alpha = EDGE_ALPHA), cell) { drawLook(option) }
    }
}

// Nothing here is text: the Arabic and the translation are bars, so no verse is typed into a drawing.
private fun DrawScope.drawLook(look: CardLook) {
    val pad = PAD.toPx()
    val middle = size.width / 2
    val inner = size.width - pad * 2
    fun bar(color: Color, y: Float, height: Float, share: Float) {
        val length = inner * share
        drawRoundRect(color, Offset(middle - length / 2, y), Size(length, height), CornerRadius(height / 2))
    }
    val mark = ORNAMENT_RADIUS.toPx()
    drawCircle(look.ornament, mark, Offset(middle, pad + mark), style = Stroke(width = 1.5.dp.toPx()))
    val thick = THICK.toPx()
    val thin = THIN.toPx()
    var y = pad + mark * 2 + GAP.toPx()
    bar(look.text, y, thick, 0.9f)
    y += thick * 2
    bar(look.text, y, thick, 0.65f)
    y += thick * 2.4f
    drawLine(look.ornament, Offset(middle - inner * 0.15f, y), Offset(middle + inner * 0.15f, y), strokeWidth = 1.dp.toPx())
    y += thin * 2.4f
    bar(look.secondary, y, thin, 0.8f)
    y += thin * 2.4f
    bar(look.secondary, y, thin, 0.55f)
    bar(look.ornament, size.height - pad - thin, thin, 0.4f)
}

private val LOOK_HEIGHT = 92.dp
private val PAD = 8.dp
private val ORNAMENT_RADIUS = 4.dp
private val GAP = 8.dp
private val THICK = 4.dp
private val THIN = 3.dp
private const val EDGE_ALPHA = 0.18f
