package com.example.quran.feature.prayer.month

import com.example.quran.core.prayer.model.PrayerNames
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.calendar.DateLead
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.Step
import com.example.quran.core.design.components.controls.StepHeader
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerMonthText
import com.example.quran.core.prayer.schedule.MonthOutlook
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.calendar.MonthNames

/**
 * The part of the month page that stays where it is while the days scroll: the arrows that move one month with the name of the month between them. A Gregorian month has under its name
 * the Hijri months its days fall in and the place; a Hijri month is set as the calendar page sets it, with its Arabic name under it, and under that the place and the Gregorian months its
 * days fall in. The name and the lines under it come in with the table ([slide]); the arrows stay still, so a reader can press one again and again, and an arrow with no month to go to
 * (the end of the Umm al-Qura table) is dimmed and in its place.
 */
@Composable
internal fun MonthBar(outlook: MonthOutlook.Ready, slide: Animatable<Float, AnimationVector1D>, hasPrevious: Boolean, hasNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val hijriLead = outlook.lead == DateLead.Hijri
    // The arrows sit level with the name of the month and not with the middle of the lines under it, as on the calendar page; the room above keeps the name off the line of the top bar.
    StepHeader(
        titleStyle = typography.entry,
        previous = Step(PrayerMonthText.previous, hasPrevious, onPrevious),
        next = Step(PrayerMonthText.following, hasNext, onNext),
        modifier = Modifier.padding(top = Spacing.m),
        contentModifier = Modifier.slidingIn(slide, TITLE_SLIDE),
        title = {
            val name = if (hijriLead) PrayerMonthWords.hijriTitle(outlook.year, outlook.month) else PrayerMonthWords.title(outlook.year, outlook.month)
            QuranText(name, typography.entry, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        },
    ) {
        if (hijriLead) {
            QuranText(MonthNames.arabic(outlook.month), typography.arabicWords.copy(fontSize = ARABIC_NAME_SIZE, lineHeight = ARABIC_NAME_LINE, fontWeight = FontWeight.Normal), color = colors.textSecondary, textAlign = TextAlign.Center)
            QuranText("${outlook.place.shownName} · ${PrayerMonthWords.gregorianSpan(outlook.days)}", typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        } else {
            PrayerMonthWords.hijriSpan(outlook.days)?.let { QuranText(it, typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center) }
            QuranText(outlook.place.title, typography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
        }
    }
}

/** The names of the six columns, set over the table where they stay while the days scroll under them. */
@Composable
internal fun ColumnHead() {
    val colors = QuranTheme.colors
    Column(Modifier.fillMaxWidth().padding(top = Spacing.xs)) {
        Row(Modifier.fillMaxWidth().padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(DAY_WIDTH + HIJRI_WIDTH))
            TABLE_PRAYERS.forEach { prayer ->
                QuranText(PrayerNames.title(prayer), QuranTheme.typography.caption.copy(fontSize = QuranTheme.typography.smallCaption.fontSize), color = colors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        HairlineDivider()
    }
}

/** The six columns of the table, in the order of the clock. */
internal val TABLE_PRAYERS = listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

private val TITLE_SLIDE = 16.dp
private val ARABIC_NAME_SIZE = 19.sp
private val ARABIC_NAME_LINE = 30.sp
