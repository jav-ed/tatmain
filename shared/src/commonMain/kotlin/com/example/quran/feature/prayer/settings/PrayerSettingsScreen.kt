package com.example.quran.feature.prayer.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.Stepper
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.PolarChoice
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.model.HighLatitudeRule
import com.example.quran.core.prayer.model.Madhab
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.model.PrayerAdjustments
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.PrayerWords

/**
 * The choices behind the prayer times (features Z3 to Z7): the place and the method open pages of their own, the rest is a few choices on this page. Each part says in a line
 * what it does, and the longer text of the rule for far north places stays behind "Read more". A choice that is not made yet says "Not chosen yet", never a guessed value. Each choice
 * is in the control that fits it (N11): the two ways of counting Asr and the three rules for a short night have long names, so rows with a ring; what to do at the poles, the minutes of
 * Imsak and the clock are a few short names, so underline tabs.
 */
@Composable
fun PrayerSettingsScreen(control: PrayerControl, onOpenPlace: () -> Unit, onOpenMethod: () -> Unit, onBack: () -> Unit) {
    val settings = control.settings
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    PageScaffold(title = "Method and place", onBack = onBack) {
        MenuRow("Place", settings.place?.title ?: "Not chosen yet", onOpenPlace, icon = LucideIcons.MapPin)
        HairlineDivider()
        MenuRow("Calculation method", settings.method?.let { "${it.displayName}\n${MethodWords.summary(it)}" } ?: "Not chosen yet", onOpenMethod, icon = LucideIcons.SlidersHorizontal)

        PageSection("Asr") {
            // One column for the rows, so the gap of the section is not put between every two of them and the hairlines sit close to them. The last hairline closes the list, as the line
            // under tabs does, so the text under it is the note of the whole choice and not the words of the last row.
            Column {
                ChoiceRow("Shafi'i, Maliki, Hanbali, Jafari", settings.madhab == Madhab.SHAFI, { control.change { it.copy(madhab = Madhab.SHAFI) } })
                HairlineDivider()
                ChoiceRow("Hanafi", settings.madhab == Madhab.HANAFI, { control.change { it.copy(madhab = Madhab.HANAFI) } })
                HairlineDivider()
            }
            QuranText("Asr begins when the shadow of an object is as long as the object plus its shadow at noon. In the Hanafi way it is twice as long, which is later.", typography.caption, color = colors.textSecondary)
        }

        PageSection("When the night is short") {
            Column {
                HighLatitudeRule.entries.forEachIndexed { index, rule ->
                    if (index > 0) HairlineDivider()
                    ChoiceRow(PrayerWords.rule(rule).replaceFirstChar { it.uppercase() }, settings.highLatitudeRule == rule, { control.change { it.copy(highLatitudeRule = rule) } })
                }
                HairlineDivider()
            }
            ExplainedText(
                short = "Far from the equator the sky may not get dark enough for Fajr or Isha. Then the night is shared by a rule, and the page tells you when it did.",
                long = "By the angle shares the night in proportion to the angle of the method: Fajr comes that part of the night before sunrise, and Isha that part after sunset. " +
                    "One seventh of the night puts them a seventh of the night from the sunrise and the sunset, and the middle of the night never lets Fajr be earlier than the middle of the night or Isha later. " +
                    "The three give nearly the same times in most places, and differ by up to an hour in the far north in summer. By the angle is the default of the app.",
                textStyle = typography.caption,
                shortColor = colors.textSecondary,
            )
        }

        PageSection("Where the sun does not rise or set") {
            UnderlineTabs(PolarChoice.entries.map { it.label }, selected = settings.polar.ordinal, onSelect = { control.change { s -> s.copy(polar = PolarChoice.entries[it]) } })
            QuranText("Within the polar circle there are days without a sunrise or a sunset, and the angles give no times. The app then says so. You can ask it to show the times of the 48th parallel at your longitude instead, and it names them as that.", typography.caption, color = colors.textSecondary)
        }

        PageSection("Add or take away minutes") {
            if (settings.place == null) {
                QuranText("Choose a saved place first. Each place keeps its own minutes.", typography.caption, color = colors.textSecondary)
            } else {
                QuranText("Your own minutes on top of the method, for a timetable you follow. They stay on this phone and apply to ${settings.place.name} only. Other saved places keep their own minutes.", typography.caption, color = colors.textSecondary)
                ADJUSTED.forEach { (prayer, name) ->
                    MinutesRow(name, minutesOf(settings.adjustments, prayer)) { step ->
                        control.change { current ->
                            // Resolve the delta against the latest queued state, so quick taps cannot reuse an old displayed value.
                            val next = minutesOf(current.adjustments, prayer) + step
                            if (next in -PrayerSettings.MAX_ADJUSTMENT_MINUTES..PrayerSettings.MAX_ADJUSTMENT_MINUTES) current.copy(adjustments = withMinutes(current.adjustments, prayer, next)) else current
                        }
                    }
                }
            }
        }

        PageSection("Imsak in Ramadan") {
            // The five in one line: as chips the last of them was left alone on a second line. The settings hold only one of these (their init requires it), so the chosen one is always found.
            UnderlineTabs(
                labels = PrayerSettings.IMSAK_CHOICES.map { if (it == 0) "None" else "$it min" },
                selected = PrayerSettings.IMSAK_CHOICES.indexOf(settings.imsakMinutes),
                onSelect = { control.change { s -> s.copy(imsakMinutes = PrayerSettings.IMSAK_CHOICES[it]) } },
            )
            QuranText("Imsak is a time some communities keep a few minutes before Fajr. Choose how long before Fajr yours is, or none. It shows on the Ramadan card, and only in Ramadan.", typography.caption, color = colors.textSecondary)
        }

        PageSection("Clock") {
            UnderlineTabs(ClockStyle.entries.map { it.label }, selected = settings.clock.ordinal, onSelect = { control.change { s -> s.copy(clock = ClockStyle.entries[it]) } })
        }
    }
}

private val ADJUSTED = listOf(Prayer.FAJR to "Fajr", Prayer.SUNRISE to "Sunrise", Prayer.DHUHR to "Dhuhr", Prayer.ASR to "Asr", Prayer.MAGHRIB to "Maghrib", Prayer.ISHA to "Isha")

private fun minutesOf(adjustments: PrayerAdjustments, prayer: Prayer): Int = when (prayer) {
    Prayer.FAJR -> adjustments.fajr
    Prayer.SUNRISE -> adjustments.sunrise
    Prayer.DHUHR -> adjustments.dhuhr
    Prayer.ASR -> adjustments.asr
    Prayer.MAGHRIB -> adjustments.maghrib
    Prayer.ISHA -> adjustments.isha
    Prayer.NONE -> error("Prayer.NONE has no adjustment")
}

private fun withMinutes(adjustments: PrayerAdjustments, prayer: Prayer, minutes: Int): PrayerAdjustments = when (prayer) {
    Prayer.FAJR -> adjustments.copy(fajr = minutes)
    Prayer.SUNRISE -> adjustments.copy(sunrise = minutes)
    Prayer.DHUHR -> adjustments.copy(dhuhr = minutes)
    Prayer.ASR -> adjustments.copy(asr = minutes)
    Prayer.MAGHRIB -> adjustments.copy(maghrib = minutes)
    Prayer.ISHA -> adjustments.copy(isha = minutes)
    Prayer.NONE -> error("Prayer.NONE has no adjustment")
}

// One time with a minus and a plus, the ring steppers of the text sizes: the buttons say which time they move, because a screen reader hears them one by one. The value stops at the limit instead of going past it.
@Composable
private fun MinutesRow(name: String, minutes: Int, onChange: (Int) -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    val controls: @Composable () -> Unit = {
        Stepper(
            valueText = minutesText(minutes),
            onDecrease = { onChange(-1) },
            onIncrease = { onChange(1) },
            canDecrease = minutes > -PrayerSettings.MAX_ADJUSTMENT_MINUTES,
            canIncrease = minutes < PrayerSettings.MAX_ADJUSTMENT_MINUTES,
            decreaseLabel = "One minute less for $name",
            increaseLabel = "One minute more for $name",
            valueWidth = 72.dp,
            atEnd = true,
        )
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Keep the normal row. At a narrow effective text width, the label must not compete with the value and two touch targets.
        if (maxWidth < 320.dp * fontScale) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                QuranText(name, QuranTheme.typography.body)
                controls()
            }
        } else {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                QuranText(name, QuranTheme.typography.body, modifier = Modifier.weight(1f))
                controls()
            }
        }
    }
}

/** "0 min", "+2 min", "-3 min". */
internal fun minutesText(minutes: Int): String = if (minutes > 0) "+$minutes min" else "$minutes min"
