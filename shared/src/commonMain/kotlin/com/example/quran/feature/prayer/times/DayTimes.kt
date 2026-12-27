package com.example.quran.feature.prayer.times

import com.example.quran.core.prayer.model.PrayerNames
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.TimedPrayer
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.time.TimeText
import com.example.quran.feature.prayer.PrayerWords

private val TIME_WIDTH = 96.dp
private val ARABIC_WIDTH = 96.dp
private val ROW_HEIGHT = 54.dp
private val SUFFIX_SIZE = 14.sp
private val NEXT_DOT_RADIUS = 3.5.dp
private val NEXT_DOT_OFFSET = 8.dp

/** How a row of the day is set: the prayer that comes next has a gold dot and is in the accent, the one that has begun is in the text color, the ones before it are quiet. */
private enum class RowLook { Passed, Current, Next, Later }

/**
 * The six times of the day, one row each with the English name, the Arabic name and the time in the voice face, set apart by hairlines and not by cards. Sunrise is a time and
 * not a prayer, so it is set quieter. On a Friday the Dhuhr row is the Jumu'ah row. At the larger text sizes the Arabic name is left out and the time takes the room it needs on one line (it
 * wrapped between its digits at twice the size).
 */
@Composable
fun DayTimes(outlook: PrayerOutlook.Ready, use24Hours: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        outlook.times.forEachIndexed { index, timed ->
            if (index > 0) HairlineDivider()
            val look = when {
                outlook.next?.prayer == timed.prayer && !outlook.next.tomorrow -> RowLook.Next
                outlook.current == timed.prayer -> RowLook.Current
                timed.utcSeconds <= outlook.nowUtcSeconds -> RowLook.Passed
                else -> RowLook.Later
            }
            TimeRow(timed, look, outlook.friday, use24Hours)
        }
    }
}

@Composable
private fun TimeRow(timed: TimedPrayer, look: RowLook, friday: Boolean, use24Hours: Boolean) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val isSunrise = timed.prayer == Prayer.SUNRISE
    val large = isLargeText()
    val name = PrayerNames.title(timed.prayer, friday)
    val time = TimeText.clockText(timed.secondOfDay, use24Hours)
    val ink = when {
        look == RowLook.Next -> colors.accent
        look == RowLook.Passed || isSunrise -> colors.textSecondary
        else -> colors.text
    }
    val weight = if (look == RowLook.Next || look == RowLook.Current) FontWeight.SemiBold else FontWeight.Normal
    val dot = colors.ornament
    val state = when (look) {
        RowLook.Next -> PrayerTimesText.next
        RowLook.Current -> PrayerTimesText.hasBegun
        RowLook.Passed -> PrayerTimesText.hasPassed
        RowLook.Later -> null
    }
    // The row keeps one height whatever its content, and the three texts of it stand on one baseline (the Arabic line box is much taller than the other two).
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (isSunrise) Spacing.compactTarget else ROW_HEIGHT)
            .semantics(mergeDescendants = true) {
                contentDescription = "$name, $time"
                if (state != null) stateDescription = state
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Column(Modifier.weight(1f).alignByBaseline()) {
                QuranText(
                    name, (if (isSunrise) typography.caption else typography.body).copy(fontWeight = weight), color = ink,
                    // The dot hangs in the margin of the page, level with the name, so the names of all the rows stay in one line.
                    modifier = Modifier.drawBehind { if (look == RowLook.Next) drawCircle(dot, NEXT_DOT_RADIUS.toPx(), Offset(-NEXT_DOT_OFFSET.toPx(), size.height / 2)) },
                )
                if (timed.prayer == Prayer.DHUHR && friday) QuranText(PrayerTimesText.inPlaceOfDhuhr, typography.caption, color = colors.textSecondary)
            }
            if (!large) QuranText(PrayerNames.arabic(timed.prayer, friday), typography.arabicWords.copy(fontSize = if (isSunrise) 18.sp else 22.sp, lineHeight = 32.sp), color = if (look == RowLook.Next) colors.accent else colors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.width(ARABIC_WIDTH).alignByBaseline())
            QuranText(
                if (isSunrise) AnnotatedString(time) else clockFace(time, SUFFIX_SIZE), (if (isSunrise) typography.caption else typography.figure).copy(fontWeight = weight),
                color = ink, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.widthIn(min = TIME_WIDTH).alignByBaseline(),
            )
        }
    }
}

/** The middle of the night and the start of its last third, under a heading in the ornament color, with a line that says how the night is counted. */
@Composable
fun NightBlock(outlook: PrayerOutlook.Ready, use24Hours: Boolean) {
    val night = outlook.night ?: return
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        HairlineDivider()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            LucideIcon(LucideIcons.Moon, colors.ornament, size = IconSize.inline)
            QuranText(PrayerTimesText.theNight, typography.label, color = colors.ornamentText, modifier = Modifier.semantics { heading() })
        }
        NightRow(PrayerTimesText.middleOfNight, TimeText.clockText(night.middle.secondOfDay, use24Hours))
        NightRow(PrayerTimesText.lastThird, TimeText.clockText(night.lastThird.secondOfDay, use24Hours))
        QuranText(PrayerWords.nightBasis(night.endsAtFajr), typography.caption, color = colors.textSecondary)
    }
}

@Composable
private fun NightRow(name: String, time: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = Spacing.xs).semantics(mergeDescendants = true) { contentDescription = "$name, $time" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        QuranText(name, QuranTheme.typography.body)
        QuranText(time, QuranTheme.typography.body.copy(fontFeatureSettings = "tnum"), textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.widthIn(min = TIME_WIDTH))
    }
}
