package com.example.quran.feature.prayer.settings

import com.example.quran.core.prayer.model.PrayerNames
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.StepperRow
import com.example.quran.core.design.components.controls.selection.SegmentedTabs
import com.example.quran.core.design.components.controls.selection.UnderlineTabs
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.pages.SettingsPaper
import com.example.quran.core.design.components.pages.PageSection
import com.example.quran.core.design.components.rows.ChoiceRow
import com.example.quran.core.design.components.rows.ChoiceRows
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.rows.ExpandableRow
import com.example.quran.core.design.components.text.ExplainedText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.PrayerNamesText
import com.example.quran.core.language.words.PrayerSettingsText
import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.language.words.SharedTimeText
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
 * what it does, and the longer text of the rule for far north places stays behind "Read more". The place stays empty until chosen. Each choice
 * is in the control that fits it (N11): the two ways of counting Asr and the three rules for a short night have long names, so rows with a ring; what to do at the poles, the minutes of
 * Imsak and the clock are a few short names, so underline tabs.
 */
@Composable
fun PrayerSettingsScreen(control: PrayerControl, onOpenPlace: () -> Unit, onOpenMethod: () -> Unit, onBack: () -> Unit) {
    val settings = control.settings
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    PageScaffold(title = PrayerTimesText.methodAndPlace, onBack = onBack, decoration = { SettingsPaper() }) {
        Column {
            MenuRow(PrayerSettingsText.place, settings.place?.title ?: PrayerWords.CHOOSE_PLACE, onOpenPlace, icon = LucideIcons.MapPin)
            HairlineDivider()
            MenuRow(PrayerTimesText.method, MethodWords.current(settings.method) + "\n" + MethodWords.summary(settings.method), onOpenMethod, icon = LucideIcons.SlidersHorizontal)
        }

        PageSection(PrayerSettingsText.clock) {
            SegmentedTabs(ClockStyle.entries.map { it.label }, selected = settings.clock.ordinal, onSelect = { control.change { s -> s.copy(clock = ClockStyle.entries[it]) } })
        }

        PageSection(PrayerNamesText.asr) {
            ChoiceRows(Madhab.entries, hasGroupNote = true) { school ->
                val title = when (school) {
                    Madhab.SHAFI -> PrayerSettingsText.asrShafi
                    Madhab.HANAFI -> PrayerSettingsText.asrHanafi
                }
                ChoiceRow(title, settings.madhab == school, { control.change { it.copy(madhab = school) } })
            }
            QuranText(PrayerSettingsText.asrAbout, typography.caption, color = colors.textSecondary)
        }

        // Keep the everyday choices in sight. The current value stays on each header even while its controls are closed.
        Column {
            HairlineDivider()
            ExpandableRow(PrayerSettingsText.adjustments, adjustmentSummary(settings), LucideIcons.Timer) {
                if (settings.place == null) {
                    MenuRow(PrayerTimesText.choosePlace, PrayerSettingsText.eachPlace, onOpenPlace, icon = LucideIcons.MapPin)
                } else {
                    QuranText(PrayerSettingsText.adjustFor(settings.place.shownName), typography.caption, color = colors.textSecondary)
                    ADJUSTED.forEach { prayer ->
                        val name = PrayerNames.title(prayer)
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
            HairlineDivider()
            ExpandableRow(PrayerSettingsText.imsakInRamadan, if (settings.imsakMinutes == 0) SharedStatesText.off else PrayerSettingsText.beforeFajr(settings.imsakMinutes), LucideIcons.Clock) {
                // The five in one line: as chips the last of them was left alone on a second line. The settings hold only one of these (their init requires it), so the chosen one is always found.
                UnderlineTabs(
                    labels = PrayerSettings.IMSAK_CHOICES.map { if (it == 0) SharedStatesText.none else SharedTimeText.minutes(it) },
                    selected = PrayerSettings.IMSAK_CHOICES.indexOf(settings.imsakMinutes),
                    onSelect = { control.change { s -> s.copy(imsakMinutes = PrayerSettings.IMSAK_CHOICES[it]) } },
                )
                QuranText(PrayerSettingsText.imsakAbout, typography.caption, color = colors.textSecondary)
            }
            // A method with its own summer rule ignores this choice, so it is not offered then.
            if (!settings.method.bringsItsOwnSummerRule) {
                HairlineDivider()
                ExpandableRow(PrayerSettingsText.shortNight, PrayerWords.rule(settings.highLatitudeRule).replaceFirstChar { it.uppercase() }, LucideIcons.Moon) {
                    ChoiceRows(HighLatitudeRule.entries, hasGroupNote = true) { rule ->
                        val title = PrayerWords.rule(rule).replaceFirstChar { it.uppercase() }
                        ChoiceRow(title, settings.highLatitudeRule == rule, { control.change { it.copy(highLatitudeRule = rule) } })
                    }
                    ExplainedText(
                        short = PrayerSettingsText.shortNightAbout,
                        long = PrayerSettingsText.shortNightMore,
                        textStyle = typography.caption,
                        shortColor = colors.textSecondary,
                    )
                }
            }
            HairlineDivider()
            ExpandableRow(PrayerSettingsText.noRise, settings.polar.label, LucideIcons.SunMoon) {
                SegmentedTabs(PolarChoice.entries.map { it.label }, selected = settings.polar.ordinal, onSelect = { control.change { s -> s.copy(polar = PolarChoice.entries[it]) } })
                QuranText(PrayerSettingsText.noRiseAbout, typography.caption, color = colors.textSecondary)
            }
        }
    }
}

private fun adjustmentSummary(settings: PrayerSettings): String {
    val place = settings.place ?: return PrayerSettingsText.placeFirst
    val adjusted = ADJUSTED.filter { minutesOf(settings.adjustments, it) != 0 }
    val only = adjusted.singleOrNull() ?: return PrayerSettingsText.adjusted(adjusted.size, place.shownName)
    return PrayerNames.title(only) + " " + minutesText(minutesOf(settings.adjustments, only)) + " · " + place.shownName
}

private val ADJUSTED = listOf(Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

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
    StepperRow(
        name, minutesText(minutes), 72.dp,
        onDecrease = { onChange(-1) }, onIncrease = { onChange(1) },
        canDecrease = minutes > -PrayerSettings.MAX_ADJUSTMENT_MINUTES,
        canIncrease = minutes < PrayerSettings.MAX_ADJUSTMENT_MINUTES,
        decreaseLabel = PrayerSettingsText.minuteLess(name), increaseLabel = PrayerSettingsText.minuteMore(name),
        modifier = Modifier.heightIn(min = 52.dp), minInlineWidth = 320.dp,
    )
}

/** "0 min", "+2 min", "-3 min". */
internal fun minutesText(minutes: Int): String = if (minutes > 0) SharedTimeText.minutes("+$minutes") else SharedTimeText.minutes(minutes)
