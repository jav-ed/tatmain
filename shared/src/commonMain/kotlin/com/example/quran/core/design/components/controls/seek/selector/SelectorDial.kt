package com.example.quran.core.design.components.controls.seek.selector

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.controls.seek.bar.SlideSeek
import com.example.quran.core.design.components.controls.seek.lens.Ruler
import com.example.quran.core.design.components.controls.seek.lens.ScrubGear
import com.example.quran.core.design.components.text.rememberNumberTexts
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.roundToInt

/** Position and zoom are read only while drawing. The player sheet and the quick selector share tick spacing and precision. */
@Composable
internal fun SelectorDial(seek: SlideSeek, preview: Boolean, ink: Color, accent: Color, modifier: Modifier) {
    val arc = seek.style == SelectorStyle.Horizon
    val type = QuranTheme.typography
    val font = if (arc) 60.sp else 48.sp
    val numbers = rememberNumberTexts(type.figure.copy(fontSize = font, lineHeight = font), seek.min, seek.max)
    val labels = rememberNumberTexts(type.caption.copy(fontSize = 12.sp, lineHeight = 14.sp), seek.min, seek.max)
    val measure = rememberTextMeasurer()
    val caption = measure.measure(seek.words.caption, type.label)
    val total = measure.measure(seek.words.total, type.label)
    Canvas(modifier.graphicsLayer {}) {
        val scrub = seek.scrub
        val resting = preview && !scrub.holding
        val cancel = seek.cancelling && !resting
        val pos = if (cancel || resting) seek.value.toFloat() else scrub.position
        val coarse = if (resting) size.width / density / (seek.max - seek.min) else seek.coarseDpPerStep
        val zoom = if (cancel || resting) 0f else ScrubGear.zoom(scrub.liftDp)
        val marks = Ruler.marks(pos, ScrubGear.dpPerStep(zoom, coarse), seek.min, seek.max, center.x / density)
        val number = numbers[pos.roundToInt()]
        val cy = when (seek.style) {
            SelectorStyle.Horizon -> 110.dp
            SelectorStyle.Bookmark -> 45.dp
            SelectorStyle.Dusk -> 73.dp
        }.toPx()
        val gap = 10.dp.toPx()
        val halfNumber = number.size.width / 2f
        val maxNumber = numbers[seek.max].size.width
        val leading = seek.style == SelectorStyle.Dusk
        val inset = 18.dp.toPx()
        val reserve = if (seek.style == SelectorStyle.Bookmark) minOf(75.dp.toPx(), size.width * .24f) else 8.dp.toPx()
        val needed = maxNumber / 2f + gap + maxOf(caption.size.width, total.size.width)
        val fit = if (leading) {
            ((size.width - 2 * inset) / (maxNumber + 2 * gap + caption.size.width + total.size.width)).coerceAtMost(1f)
        } else ((center.x - reserve) / needed).coerceIn(.55f, 1f)
        // The Dusk heading begins under Keep. The pointer remains centred on every design.
        val cx = when {
            !leading -> center.x
            layoutDirection == LayoutDirection.Rtl -> size.width - inset - fit * (total.size.width + gap + halfNumber)
            else -> inset + fit * (caption.size.width + gap + halfNumber)
        }
        scale(fit, Offset(cx, cy)) {
            drawText(number, if (cancel) accent else ink, Offset(cx - halfNumber, cy - number.size.height / 2f))
            drawText(caption, ink, Offset(cx - halfNumber - gap - caption.size.width, cy - caption.size.height / 2f))
            drawText(total, ink, Offset(cx + halfNumber + gap, cy - total.size.height / 2f))
        }
        val baseline = size.height - (if (arc) 66.dp else 56.dp).toPx()
        val rise = if (arc) 29.dp.toPx() else 0f
        fun level(x: Float): Float {
            val part = (x - center.x) / center.x
            return baseline + rise * part * part
        }
        fun faded(x: Float): Color {
            val edge = (minOf(x, size.width - x) / (size.width * .16f)).coerceIn(0f, 1f)
            return ink.copy(alpha = edge * if (cancel) .36f else 1f)
        }
        val rail = Path().apply {
            moveTo(0f, baseline + rise)
            quadraticTo(center.x, baseline - rise, size.width, baseline + rise)
        }
        drawPath(rail, accent.copy(alpha = .5f), style = Stroke(.8.dp.toPx()))
        for (tick in marks.ticks) {
            val x = center.x + tick.offsetDp.dp.toPx()
            val base = Offset(x, level(x))
            val height = if (tick.isEnd) 26f else (7 + tick.level * 3).toFloat()
            val color = faded(x)
            val alpha = if (tick.isEnd) 1f else (.4f + .1f * tick.level) * tick.alpha
            rotate(if (arc) (x - center.x) / center.x * 17f else 0f, base) {
                drawLine(color.copy(alpha = color.alpha * alpha), base - Offset(0f, 3.dp.toPx()),
                    base - Offset(0f, height.dp.toPx()), 1.4.dp.toPx(), StrokeCap.Round)
            }
        }
        for (label in marks.labels) {
            val x = center.x + label.offsetDp.dp.toPx()
            val text = labels[label.step]
            drawText(text, faded(x), Offset(x - text.size.width / 2f, level(x) + 3.dp.toPx()))
        }
        val tip = Offset(center.x, baseline - 32.dp.toPx())
        drawLine(accent, tip, Offset(center.x, baseline), 2.5.dp.toPx(), StrokeCap.Round)
        rotate(45f, tip) { drawRect(accent, tip - Offset(2.5.dp.toPx(), 2.5.dp.toPx()), Size(5.dp.toPx(), 5.dp.toPx())) }
    }
}
