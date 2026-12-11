package com.example.quran.feature.prayer.times

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.endAtBaseline
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.time.TimeText
import com.example.quran.feature.prayer.PrayerWords

/**
 * The prayer that comes next on the paper of a page, the way the overview over the home draws it: see [NextPrayerFace]. The prayer times page sets the same face in
 * [NextPrayerCard].
 */
@Composable
fun NextPrayerHero(outlook: PrayerOutlook.Ready, use24Hours: Boolean) {
    val colors = QuranTheme.colors
    NextPrayerFace(outlook, use24Hours, HeroLook(name = colors.textSecondary, time = colors.accent, quiet = colors.textSecondary, tight = false))
}

/** The colors the next prayer is set in, and whether the line of its figure ends under its digits ([tight]) or keeps the room the font leaves under them. */
internal class HeroLook(val name: Color, val time: Color, val quiet: Color, val tight: Boolean)

/**
 * The prayer that comes next: its name in the voice face, its time in the one large figure of the page, and the time left in words. When the prayer changes the name and the
 * time give way to each other with a short fade, the one movement of the page. While Fajr is the prayer that has begun, a line says when it ends. The arc under it (see
 * [SunArc]) is the only picture, so the six times below can be read at a glance.
 */
@Composable
internal fun NextPrayerFace(outlook: PrayerOutlook.Ready, use24Hours: Boolean, look: HeroLook) {
    val typography = QuranTheme.typography
    val next = outlook.next
    if (next == null) {
        QuranText("The Fajr of tomorrow cannot be worked out, so the next prayer is not known.", typography.caption, color = look.quiet)
        return
    }
    val fade = motionSpec<Float>()
    val heading = PrayerWords.nextHeading(next.prayer, next.tomorrow, outlook.friday)
    val time = TimeText.clockText(next.secondOfDay, use24Hours)
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "Next prayer: $heading at $time, ${TimeText.timeLeftSpoken(next.secondsLeft)}" },
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        AnimatedContent(
            targetState = HeroFace(next.prayer, next.tomorrow, time),
            transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
            label = "next prayer",
        ) { face ->
            Column {
                QuranText(PrayerWords.nextHeading(face.prayer, face.tomorrow, outlook.friday), typography.entry, color = look.name)
                // The figure is as large as the page allows: a reader who made all text very large still has the time on one line.
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(MAX_FIGURE_FONT_SCALE))) {
                    QuranText(
                        clockFace(face.time, typography.display.fontSize / 3), typography.display, color = look.time,
                        modifier = if (look.tight) Modifier.endAtBaseline(ROOM_UNDER_DIGITS) else Modifier,
                    )
                }
            }
        }
        QuranText(TimeText.timeLeftText(next.secondsLeft), typography.body, color = look.quiet)
        if (outlook.current == Prayer.FAJR) {
            QuranText(PrayerWords.fajrEnds(TimeText.clockText(outlook.timeOf(Prayer.SUNRISE).secondOfDay, use24Hours)), typography.caption, color = look.quiet)
        }
    }
}

// Past this the figure of 80 sp would not fit a phone's width.
private const val MAX_FIGURE_FONT_SCALE = 1.3f

// A tight figure ends this far under its baseline, so the words under it stand close to its digits.
private val ROOM_UNDER_DIGITS = 4.dp

// What the hero shows, so that it fades only when the prayer or its time changes and not every minute when only the time left does.
private data class HeroFace(val prayer: Prayer, val tomorrow: Boolean, val time: String)
