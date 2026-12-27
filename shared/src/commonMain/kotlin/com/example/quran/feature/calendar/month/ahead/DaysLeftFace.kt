package com.example.quran.feature.calendar.month.ahead

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.CalendarPageText
import com.example.quran.core.time.TimeText
import com.example.quran.feature.calendar.month.sky.MoonDisc
import com.example.quran.feature.calendar.month.sky.SkyInk
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * How many days are left until [chosen], large under an arc. The arc is the way from the last time to the next: what is behind is gold, and today is the moon of tonight ([moonAge]), which comes
 * a little nearer to the end every day. Every day that is counted to has the same arc, so the names under it only change the number and the place of the moon.
 */
@Composable
internal fun DaysLeftFace(days: List<DayAhead>, chosen: DayAhead, moonAge: Double, onChoose: (DayAhead) -> Unit, modifier: Modifier = Modifier) {
    val typography = QuranTheme.typography
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // The words stand under the arc; at large text they would run through it, so there a smaller arc stands over them.
        if (isLargeText()) {
            Box(Modifier.widthIn(max = SMALL_ARC_WIDTH)) { Way(chosen.wayBehind, moonAge) }
            Words(chosen)
        } else Box(Modifier.widthIn(max = ARC_WIDTH).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            Way(chosen.wayBehind, moonAge)
            Words(chosen)
        }
        FlowRow(Modifier.padding(top = Spacing.m), horizontalArrangement = Arrangement.Center) {
            days.forEach { day ->
                val isChosen = day == chosen
                Box(Modifier.heightIn(min = Spacing.compactTarget).clip(ControlStyle.compact).selectable(isChosen, role = Role.Tab) { onChoose(day) }.padding(horizontal = Spacing.m), contentAlignment = Alignment.Center) {
                    QuranText(day.name, typography.label.copy(fontWeight = if (isChosen) FontWeight.SemiBold else FontWeight.Normal), color = if (isChosen) SkyInk.gold else SkyInk.quiet)
                }
            }
        }
    }
}

@Composable
private fun Words(day: DayAhead) {
    val typography = QuranTheme.typography
    Column(
        Modifier.clearAndSetSemantics { heading(); contentDescription = "${DaysAhead.sentence(day)}, ${TimeText.dayText(day.date)}" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Today and tomorrow are words: a large 0 or 1 would read as a fault.
        if (day.daysLeft > 1) {
            QuranText("${day.daysLeft}", typography.display, color = SkyInk.text, maxLines = 1)
            QuranText(DaysAhead.underNumber(day), typography.entry, color = SkyInk.text, textAlign = TextAlign.Center)
            QuranText(CalendarPageText.onDate(TimeText.dayText(day.date)), typography.caption, color = SkyInk.quiet, textAlign = TextAlign.Center)
        } else {
            QuranText(DaysAhead.sentence(day), typography.title, Modifier.widthIn(max = SENTENCE_WIDTH), color = SkyInk.text, textAlign = TextAlign.Center)
            QuranText(TimeText.dayText(day.date), typography.caption, color = SkyInk.quiet, textAlign = TextAlign.Center)
        }
    }
}

// A half circle that runs the way the reader reads. It is a picture of the number under it, so a screen reader passes it.
@Composable
private fun Way(behind: Float, moonAge: Double) {
    val here by animateFloatAsState(behind, motionSpec(Motion.TRAVEL_MILLIS), label = "days left")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(Modifier.fillMaxWidth().padding(MOON / 2).aspectRatio(2f)) {
        Canvas(Modifier.matchParentSize()) {
            val whole = Size(size.width, size.width)
            val sweep = 180f * here * if (rtl) -1 else 1
            drawArc(AHEAD, 180f, 180f, useCenter = false, size = whole, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
            drawArc(SkyInk.gold, if (rtl) 0f else 180f, sweep, useCenter = false, size = whole, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(SkyInk.gold, GOAL.toPx(), Offset(if (rtl) 0f else size.width, size.height))
        }
        // The place is read while laying out, so the way of the moon to another day recomposes nothing. It is placed on the glass (absolute), like the arc.
        MoonDisc({ moonAge }, Modifier.align(AbsoluteAlignment.TopLeft).onArc { if (rtl) 1 - here else here }.size(MOON))
    }
}

// Puts a disc with its middle on the half circle that fills the box: 0 is the left end, 1 the right one.
private fun Modifier.onArc(share: () -> Float): Modifier = layout { measurable, constraints ->
    val disc = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(constraints.maxWidth, constraints.maxHeight) {
        val radius = constraints.maxWidth / 2f
        val angle = PI * (1 - share())
        val place = IntOffset((radius + radius * cos(angle)).roundToInt() - disc.width / 2, (radius - radius * sin(angle)).roundToInt() - disc.height / 2)
        disc.place(place)
    }
}

private val AHEAD = Color(0xFFDCE6F5).copy(alpha = .4f)
private val ARC_WIDTH = 312.dp
private val SMALL_ARC_WIDTH = 220.dp
private val SENTENCE_WIDTH = 200.dp
private val MOON = 30.dp
private val GOAL = 5.5.dp
