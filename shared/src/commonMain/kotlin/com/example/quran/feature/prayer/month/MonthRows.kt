package com.example.quran.feature.prayer.month

import com.example.quran.core.prayer.model.PrayerNames
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.ControlStyle
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerMonthText
import com.example.quran.core.prayer.schedule.MonthDay
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.time.TimeText
import kotlin.math.abs

internal val DAY_WIDTH = 40.dp
internal val HIJRI_WIDTH = 26.dp
private val ROW_HEIGHT = 46.dp
private val ROW_SLIDE = 24.dp
private const val FRIDAY = 5

/**
 * How a month comes in when the reader moves to it: from the side it lies on (a later month from the right, an earlier one from the left), fading in as it settles.
 * [slide] runs from 1 or -1 to 0 and is read while drawing, so a whole month moves without being recomposed.
 */
internal fun Modifier.slidingIn(slide: Animatable<Float, AnimationVector1D>, distance: Dp = ROW_SLIDE): Modifier = graphicsLayer {
    alpha = 1f - abs(slide.value)
    translationX = slide.value * distance.toPx()
}

/**
 * One day of the table, with the date of the calendar that leads ([lead]) large and the other beside it small and quiet. In a Gregorian month the Hijri day is the small gold number and
 * a new Hijri month is announced by a gold line over its first day, so the reader sees where it begins without a column for it. In a Hijri month the Gregorian day is the small
 * number, and the first of a Gregorian month carries its short name under it. Today is held in a soft wash, and in it the prayer that comes next ([next]) is in the accent, as on
 * the page of the day. Fridays are in the accent, with Dhuhr as the Jumu'ah time. [first] is the first row of the table: the head of the columns is its line.
 */
@Composable
internal fun DayRow(day: MonthDay, lead: DateLead, isToday: Boolean, next: Prayer?, first: Boolean, use24Hours: Boolean, slide: Animatable<Float, AnimationVector1D>) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val friday = day.day.dayOfWeek == FRIDAY
    val marked = day is MonthDay.Times && day.parallel != null
    val spoken = buildString {
        append(TimeText.dayText(day.day))
        day.hijri?.let { append(", ${it.date}") }
        if (isToday) append(PrayerMonthText.spokenToday)
        if (day is MonthDay.Times) day.times.forEach { append(", ${PrayerNames.title(it.prayer, friday)} ${TimeText.clockText(it.secondOfDay, use24Hours)}") } else append(PrayerMonthText.spokenNoTimes)
    }
    Column(Modifier.fillMaxWidth().slidingIn(slide)) {
        val start = day.hijri?.date?.takeIf { it.day == 1 && lead == DateLead.Gregorian }
        if (start != null) QuranText(PrayerMonthWords.hijriMonthStart(start), typography.label, color = colors.ornamentText, modifier = Modifier.padding(top = if (first) Spacing.s else Spacing.m, bottom = Spacing.xs))
        else if (!first) HairlineDivider()
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = ROW_HEIGHT)
                .clip(ControlStyle.inline)
                .then(if (isToday) Modifier.background(colors.highlight) else Modifier)
                .padding(vertical = Spacing.xs)
                .semantics(mergeDescendants = true) { contentDescription = spoken },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val leadNumber = if (lead == DateLead.Hijri) requireNotNull(day.hijri) { "A day of a Hijri month has its Hijri date, ${day.day} has none" }.date.day else day.day.day
            Column(Modifier.width(DAY_WIDTH), horizontalAlignment = Alignment.CenterHorizontally) {
                QuranText(leadNumber.toString() + if (marked) "†" else "", typography.body.copy(fontWeight = FontWeight.SemiBold), color = if (friday) colors.accent else colors.text)
                QuranText(TimeText.weekdayShort(day.day.dayOfWeek), typography.caption.copy(fontSize = typography.smallCaption.fontSize), color = if (friday) colors.accent else colors.textSecondary)
            }
            Column(Modifier.width(HIJRI_WIDTH), horizontalAlignment = Alignment.CenterHorizontally) {
                if (lead == DateLead.Hijri) {
                    QuranText(day.day.day.toString(), typography.caption, color = colors.textSecondary)
                    if (day.day.day == 1) QuranText(TimeText.monthShort(day.day.month), typography.caption.copy(fontSize = typography.smallCaption.fontSize), color = colors.textSecondary)
                } else day.hijri?.let { QuranText(it.date.day.toString(), typography.caption, color = colors.ornamentText) }
            }
            when (day) {
                is MonthDay.NoTimes -> QuranText(PrayerMonthText.noTimes, typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                is MonthDay.Times -> day.times.forEach { timed ->
                    val text = TimeText.clockText(timed.secondOfDay, use24Hours).substringBefore(' ') + if (timed.prayer in day.limited) "*" else ""
                    val stressed = (isToday && timed.prayer == next) || (friday && timed.prayer == Prayer.DHUHR)
                    QuranText(
                        text,
                        typography.figure.copy(fontSize = typography.caption.fontSize, lineHeight = typography.caption.lineHeight, fontWeight = if (stressed) FontWeight.SemiBold else FontWeight.Normal),
                        color = if (stressed) colors.accent else if (timed.prayer == Prayer.SUNRISE) colors.textSecondary else colors.text,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
