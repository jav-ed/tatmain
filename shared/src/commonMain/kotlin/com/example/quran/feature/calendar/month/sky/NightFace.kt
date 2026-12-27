package com.example.quran.feature.calendar.month.sky

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.calendar.MoonPhase
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.CalendarPageText
import com.example.quran.feature.calendar.month.ahead.DayAhead
import com.example.quran.feature.calendar.month.ahead.DaysAhead

/**
 * The selected day under its moon: the weekday, the day of the calendar the reader put first as the one large figure, its month (with the Arabic name of a Hijri month, [arabicMonth]) and the
 * other calendar with the count. Under it the days left until [ahead], which is Ramadan for most of the year; a tap opens the face with the arc ([onOpenAhead]).
 */
@Composable
internal fun NightFace(lines: DateLines, isToday: Boolean, arabicMonth: String?, countLine: String, moonAge: Double, moonLight: () -> Float, ahead: DayAhead?, onOpenAhead: () -> Unit, modifier: Modifier = Modifier) {
    val typography = QuranTheme.typography
    // At large text the number and the moon leave no room for a word of the Arabic name, and an Arabic word must never be broken: there it has a line of its own.
    val large = isLargeText()
    val arabicStyle = typography.arabicWords.copy(fontSize = ARABIC_SIZE, lineHeight = ARABIC_LINE, fontWeight = FontWeight.Normal)
    val weekday = if (isToday) CalendarPageText.todayWeekday(lines.weekday) else lines.weekday
    // The other calendar, and the name of the count: a reader never takes it for the only way to count.
    val under = listOfNotNull(lines.other, countLine).joinToString(" · ")
    Column(modifier.fillMaxWidth()) {
        Column(Modifier.semantics(mergeDescendants = true) { heading(); contentDescription = "$weekday, ${lines.lead}, $under" }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    QuranText(weekday, typography.label, color = SkyInk.gold)
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        QuranText(lines.leadDay, typography.display, Modifier.alignBy(LastBaseline), color = SkyInk.text, maxLines = 1)
                        // Beside its number, as an Arabic date is read. There a long name takes a second line without making the sky taller, which would push the grid down as the months pass.
                        if (!large) arabicMonth?.let { QuranText(it, arabicStyle, Modifier.weight(1f, fill = false).alignBy(LastBaseline), color = SkyInk.gold) }
                    }
                }
                MovingMoon(moonAge, moonLight, Modifier.padding(start = Spacing.s).size(if (large) SMALLER_MOON else MOON))
            }
            // The name has the whole width under the moon: "Jumada al-Akhirah 1448" does not fit beside it.
            QuranText(lines.leadRest, typography.entry, color = SkyInk.text)
            if (large) arabicMonth?.let { QuranText(it, arabicStyle, color = SkyInk.gold) }
            QuranText(under, typography.caption, color = SkyInk.quiet)
        }
        if (ahead != null) AheadLine(ahead, onOpenAhead)
    }
}

@Composable
private fun AheadLine(day: DayAhead, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = CalendarPageText.showDaysLeft, onClick = onOpen).heightIn(min = Spacing.controlHeight).padding(vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        val answer = DaysAhead.answer(day)
        val sentence = DaysAhead.sentence(day)
        QuranText(buildAnnotatedString {
            append(sentence.substring(0, answer.first))
            // "46 days" stays one piece: at larger text the line broke between the number and its word. The glue is only for the eye, a screen reader gets the plain sentence.
            withStyle(SpanStyle(color = SkyInk.gold, fontWeight = FontWeight.Medium)) { append(sentence.substring(answer).replace(' ', NO_BREAK_SPACE)) }
            append(sentence.substring(answer.last + 1))
        }, QuranTheme.typography.entry, Modifier.weight(1f).semantics { contentDescription = sentence }, color = SkyInk.text)
        LucideIcon(LucideIcons.ChevronRight, SkyInk.quiet, size = IconSize.inline)
    }
}

// The moon goes to the night of another day the short way round, through the full or the new moon, and stands there at once when the device asks for less motion.
@Composable
private fun MovingMoon(age: Double, light: () -> Float, modifier: Modifier) {
    val shown = remember { Animatable(age.toFloat()) }
    val spec = motionSpec<Float>(Motion.TRAVEL_MILLIS)
    LaunchedEffect(age) {
        val month = MoonPhase.SYNODIC_DAYS
        val way = (age - shown.targetValue + month / 2).mod(month) - month / 2
        shown.animateTo((shown.targetValue + way).toFloat(), spec)
    }
    MoonDisc({ shown.value.toDouble() }, modifier, light)
}

private const val NO_BREAK_SPACE = '\u00A0'
private val MOON = 136.dp
private val SMALLER_MOON = 104.dp
private val ARABIC_SIZE = 20.sp
private val ARABIC_LINE = 28.sp
