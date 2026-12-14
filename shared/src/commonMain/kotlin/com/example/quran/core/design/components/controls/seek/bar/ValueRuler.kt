package com.example.quran.core.design.components.controls.seek.bar

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.composeunstyled.UnstyledSlider
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.roundToInt

@Composable
fun ValueRuler(
    value: Int, range: IntRange, description: String, valueText: String,
    change: (Int) -> Unit, modifier: Modifier = Modifier, graduated: Boolean = true,
    onChangeFinished: (() -> Unit)? = null,
) {
    require(range.first < range.last && value in range) { "$description needs a value in a non-empty interval. Received $value for $range" }
    val intervals = range.last - range.first
    val c = QuranTheme.colors
    val diameter = if (graduated) 24.dp else 16.dp
    UnstyledSlider(
        value = value.toFloat(), onValueChange = { change(it.roundToInt()) },
        onValueChangeFinished = onChangeFinished,
        valueRange = range.first.toFloat()..range.last.toFloat(), steps = intervals - 1,
        modifier = modifier.fillMaxWidth().height(Spacing.touchTarget).semantics {
            contentDescription = description
            stateDescription = valueText
        },
        track = { state ->
            Canvas(Modifier.fillMaxWidth().height(32.dp)) {
                val inset = diameter.toPx() / 2
                val span = size.width - 2 * inset
                val rtl = layoutDirection == LayoutDirection.Rtl
                fun x(fraction: Float) = inset + span * (if (rtl) 1f - fraction else fraction)
                if (graduated) {
                    // A tick for each possible value, with taller marks every five.
                    for (n in range) {
                        val h = when {
                            n % 15 == 0 -> 11.dp
                            n % 5 == 0 -> 8.dp
                            else -> 4.dp
                        }.toPx()
                        val at = x((n - range.first).toFloat() / intervals)
                        drawLine(if (n <= value) c.text else c.edge, Offset(at, center.y - h), Offset(at, center.y + h),
                            if (n % 5 == 0) 1.5.dp.toPx() else 1.dp.toPx(), StrokeCap.Round)
                    }
                } else {
                    val cap = 1.5.dp.toPx()
                    drawLine(c.divider, Offset(cap, center.y), Offset(size.width - cap, center.y), cap * 2, StrokeCap.Round)
                    drawLine(c.accent, Offset(if (rtl) size.width - cap else cap, center.y), Offset(x(state.fraction), center.y), cap * 2, StrokeCap.Round)
                }
            }
        },
        thumb = { state ->
            val fill = if (graduated) c.ornament else c.accent
            val halo by animateColorAsState(if (state.isDragging || state.isFocused) c.edge else c.edge.copy(alpha = 0f), motionSpec())
            Box(Modifier.size(diameter).drawBehind {
                drawCircle(halo, radius = size.width / 2 + Spacing.xs.toPx(), style = Stroke(1.dp.toPx()))
            }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(diameter).background(fill, CircleShape), contentAlignment = Alignment.Center) {
                    if (graduated) Box(Modifier.size(Spacing.s).background(c.background, CircleShape))
                }
            }
        },
    )
}
