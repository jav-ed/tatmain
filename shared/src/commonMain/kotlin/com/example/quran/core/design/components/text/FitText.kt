package com.example.quran.core.design.components.text

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.layout.forTextScale
import com.example.quran.core.design.theme.QuranTheme

/**
 * A name that stands on one line at any width: it is set in [style] and steps down, in steps of half a size, to the largest size that fits, and the text itself is never touched or broken.
 * For a line that must not wrap and has no room to spare: the Bismillah of the first-run card on a phone of 320 dp, the Arabic name on the card of the menu, the name of the surah in the
 * top bar of the reader ("63. Al-Munaafiqoon" broke after its hyphen on a phone of 320 dp). The smallest size is [smallest] in dp, which the system text size does not scale (at twice the
 * size a smallest of 20 sp is 40 dp and a Bismillah of 288 dp did not fit its card of 280, and its last word was cut): a line that is small is better than a line that is cut. A big size grows
 * at most as much as everywhere else ([forTextScale]).
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = QuranTheme.colors.text,
    textAlign: TextAlign = TextAlign.Unspecified,
    smallest: Dp = SMALLEST,
) = FitText(AnnotatedString(text), style, modifier, color, textAlign, smallest)

/** Fit the whole line while keeping explicit span sizes, for example the AM/PM suffix. */
@Composable
fun FitText(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = QuranTheme.colors.text,
    textAlign: TextAlign = TextAlign.Unspecified,
    smallest: Dp = SMALLEST,
) {
    val density = LocalDensity.current
    val shown = style.forTextScale(density.fontScale)
    val floor = with(density) { smallest.toSp() }
    BasicText(
        text = text,
        modifier = modifier,
        style = shown.copy(color = color, textAlign = textAlign),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = if (floor.value < shown.fontSize.value) floor else shown.fontSize, maxFontSize = shown.fontSize, stepSize = 0.5.sp),
    )
}

private val SMALLEST = 14.dp
