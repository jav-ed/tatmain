package com.example.quran.feature.reader.actions.bars

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.theme.QuranTheme

/**
 * What the bars that rise over the bottom of the reader stand on: the colour of the page, fading in from the text above and solid under the bar, down to the very edge of the screen (a line of text cut off at the edge, even a faint one, looks like a mistake). Without it the lines
 * of the text run on around and below a bar and show in the strip the system's navigation bar leaves; with it the text fades out under the bar and the bar stands calm on the paper. It takes the place of the bar
 * in the reader (put [modifier] on it, not on the bar) and takes its own height from the bar and the room for the fade above it.
 */
@Composable
fun BarVeil(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val paper = QuranTheme.colors.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                // The gradient ends where the bar's own room begins and stays at its last colour below that.
                drawRect(Brush.verticalGradient(0f to Color.Transparent, 1f to paper, startY = 0f, endY = FADE_HEIGHT.toPx()))
            }
            .padding(top = FADE_HEIGHT),
        contentAlignment = Alignment.BottomCenter,
    ) { content() }
}

private val FADE_HEIGHT = 28.dp
