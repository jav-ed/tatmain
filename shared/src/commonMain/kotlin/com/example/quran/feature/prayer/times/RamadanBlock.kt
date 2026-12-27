package com.example.quran.feature.prayer.times

import com.example.quran.core.design.components.cards.PageCard
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerNamesText
import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.prayer.schedule.RamadanDay
import com.example.quran.core.time.TimeText

/**
 * The Ramadan card of the prayer times page (feature Z10), there only on a day of Ramadan by the reader's count: the card of the app, with the day of the month as the small
 * gold line, the time to the next change of the fast in the voice of the app, a fine gold line that fills as the fast of the day goes, the times that bound it, and under them one dot for
 * each day of the month (the days that are over filled, today ringed). The headline gives way to the next with a short fade when the fast changes, and the line follows the day as it goes.
 */
@Composable
fun RamadanBlock(day: RamadanDay, use24Hours: Boolean, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val beginsTime = TimeText.clockText(day.fastBegins.secondOfDay, use24Hours)
    val iftarTime = TimeText.clockText(day.iftar.secondOfDay, use24Hours)
    val fade = motionSpec<Float>()
    PageCard(modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = RamadanWords.spoken(day, iftarTime, beginsTime) }) {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.l).animateContentSize(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            QuranText(RamadanWords.label(day), typography.label, color = colors.ornamentText)
            AnimatedContent(
                targetState = RamadanWords.headline(day) to RamadanWords.caption(day, iftarTime, beginsTime),
                transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
                label = "ramadan headline",
            ) { (headline, caption) ->
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    QuranText(headline, typography.title)
                    QuranText(caption, typography.caption, color = colors.textSecondary)
                }
            }
            FastLine(day.progress, Modifier.padding(top = Spacing.m))
            TimesRow(day, use24Hours, Modifier.padding(top = Spacing.s))
            DayDots(day.dayNumber, day.daysInMonth, Modifier.padding(top = Spacing.m))
        }
    }
}

// The fine line of the fast of the day: the track is quiet, the fill is gold and follows the day at the pace of the app.
@Composable
private fun FastLine(progress: Float, modifier: Modifier) {
    val colors = QuranTheme.colors
    val shown by animateFloatAsState(progress, motionSpec<Float>(Motion.FOLLOW_MILLIS))
    val track = colors.divider
    val fill = colors.ornament
    Canvas(modifier.fillMaxWidth().height(LINE_THICKNESS)) {
        val round = CornerRadius(size.height / 2)
        drawRoundRect(track, Offset.Zero, size, round)
        if (shown > 0f) drawRoundRect(fill, Offset.Zero, Size(size.width * shown.coerceIn(0f, 1f), size.height), round)
    }
}

// What bounds the fast: Imsak where the reader chose one, then Fajr, and iftar at the end. Each is a small label over its time in the figure face.
@Composable
private fun TimesRow(day: RamadanDay, use24Hours: Boolean, modifier: Modifier) {
    val times = buildList {
        if (day.imsak != null) add(PrayerNamesText.imsak to day.imsak.secondOfDay)
        add((if (day.imsak != null) PrayerNamesText.fajr else PrayerTimesText.fastBeginsLabel) to day.fajr.secondOfDay)
        add(PrayerNamesText.iftar to day.iftar.secondOfDay)
    }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        times.forEachIndexed { index, (label, secondOfDay) ->
            val align = when (index) {
                0 -> Alignment.Start
                times.lastIndex -> Alignment.End
                else -> Alignment.CenterHorizontally
            }
            Column(horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(LABEL_GAP)) {
                QuranText(label, QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary)
                QuranText(clockFace(TimeText.clockText(secondOfDay, use24Hours), SUFFIX_SIZE), QuranTheme.typography.figure, textAlign = TextAlign.Center)
            }
        }
    }
}

// One dot for each day of the month, spread over the width of the card: the days that are over are filled, today is ringed with a dot inside, the days to come are rings.
@Composable
private fun DayDots(today: Int, days: Int, modifier: Modifier) {
    val colors = QuranTheme.colors
    val gold = colors.ornament
    val quiet = colors.textSecondary
    Canvas(modifier.fillMaxWidth().height(DOT_AREA)) { drawDots(today, days, gold, quiet) }
}

private fun DrawScope.drawDots(today: Int, days: Int, gold: Color, quiet: Color) {
    val step = size.width / days
    val y = size.height / 2
    val small = DOT_RADIUS.toPx()
    val stroke = Stroke(width = 1.dp.toPx())
    for (number in 1..days) {
        val center = Offset(step * (number - 0.5f), y)
        when {
            number < today -> drawCircle(gold, small, center)
            number == today -> {
                drawCircle(gold, TODAY_RADIUS.toPx(), center, style = Stroke(width = 1.5.dp.toPx()))
                drawCircle(gold, small, center)
            }
            else -> drawCircle(quiet, small * FUTURE_SHARE, center, style = stroke)
        }
    }
}

private val LINE_THICKNESS = 3.dp
private val DOT_AREA = 14.dp
private val DOT_RADIUS = 2.6.dp
private val TODAY_RADIUS = 5.5.dp
private val SUFFIX_SIZE = 12.sp
private val LABEL_GAP = 3.dp
private const val FUTURE_SHARE = 1.1f
