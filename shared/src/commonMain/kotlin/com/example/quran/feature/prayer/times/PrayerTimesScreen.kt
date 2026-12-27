package com.example.quran.feature.prayer.times

import com.example.quran.core.language.words.PrayerReasonsText
import com.example.quran.core.language.words.PrayerTimesText
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.feature.prayer.call.voices.DefaultVoiceRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.quran.core.calendar.CalendarSettings
import com.example.quran.core.calendar.DateLines
import com.example.quran.core.calendar.count.HijriConverter
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.buttons.IconSymbolButton
import com.example.quran.core.design.components.controls.buttons.PrimaryButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.qibla.qiblaBearing
import com.example.quran.core.prayer.PolarChoice
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.PrayerSettings
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.prayer.schedule.ramadanOf
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.prayer.call.AdhanVoicesRow
import com.example.quran.feature.prayer.call.CallControl
import com.example.quran.feature.prayer.call.CallRow
import com.example.quran.feature.prayer.call.setup.CallPermissionNotice
import com.example.quran.feature.prayer.call.soundDoorWords
import com.example.quran.feature.prayer.call.voices.SoundSheetLayers
import com.example.quran.feature.prayer.call.voices.SoundSheets
import com.example.quran.feature.prayer.call.voices.rememberSoundSheets
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.month.PrayerMonthWords
import com.example.quran.feature.prayer.PrayerWords
import com.example.quran.core.design.scene.window.SceneView

/**
 * The prayer times page (feature Z1, Z2): the place, the prayer that comes next with the time left and the door to its sound, the date over the six times of the day, the night, and in
 * short what the times are calculated from. Until the reader has chosen a place the page asks for it ([PrayerSetup]) and shows nothing else, and on a day without times
 * it says why: it never shows a time it cannot calculate. Project_Manag/Docs/Azan/screens.md.
 */
@Composable
fun PrayerTimesScreen(
    control: PrayerControl,
    /** The sky and land of this hour, the window the next prayer stands on. Made where the features are wired together, as it is the home's picture. */
    window: SceneView,
    onOpenQibla: () -> Unit, onOpenSettings: () -> Unit, onOpenPlace: () -> Unit, onOpenMethod: () -> Unit, onOpenCalendar: () -> Unit, onOpenMonth: () -> Unit, onOpenCall: () -> Unit, onBack: () -> Unit,
) {
    val now by rememberNowSeconds(control.clock)
    val outlook = remember(control.settings, control.calendar, now) { prayerOutlook(control.settings, control.clock, now, control.calendar) }
    val sheets = rememberSoundSheets()
    // The sheet of the sounds needs the downloads and the phone's player, as the sound choices of the call page do: a phone that has neither has no door to it.
    val soundCall = control.call?.takeIf { it.audio != null && it.downloads != null }
    Box {
        PageScaffold(
            title = SharedPagesText.prayerTimes,
            // A long search or coordinate form must not leave the next prayer scrolled off the top.
            panelKey = outlook is PrayerOutlook.NotSet,
            onBack = onBack,
            // The choices of the times are one touch away at the top, where a reader looks for them, and not a row at the end of a long page.
            actions = {
                IconSymbolButton(LucideIcons.Compass, PrayerTimesText.openQibla, onOpenQibla, tint = QuranTheme.colors.accent)
                if (outlook !is PrayerOutlook.NotSet) IconSymbolButton(LucideIcons.SlidersHorizontal, PrayerTimesText.methodAndPlace, onOpenSettings, tint = QuranTheme.colors.text)
            },
        ) {
            when (outlook) {
                is PrayerOutlook.NotSet -> {
                    PrayerSetup(control, onOpenMethod)
                    if (soundCall != null) DefaultVoiceRow(soundCall, sheets::chooseDefault)
                }
                is PrayerOutlook.Unavailable -> NoTimesBlock(outlook, control, onOpenPlace)
                is PrayerOutlook.Ready -> ReadyBlock(outlook, window, control.settings, control.calendar, control.call, soundCall, sheets, onOpenQibla, onOpenMethod, onOpenCalendar, onOpenMonth, onOpenCall)
            }
        }
        if (soundCall != null) SoundSheetLayers(soundCall, sheets, window)
    }
}

@Composable
private fun ColumnScope.ReadyBlock(
    outlook: PrayerOutlook.Ready, window: SceneView, settings: PrayerSettings, calendar: CalendarSettings, call: CallControl?, soundCall: CallControl?, sheets: SoundSheets,
    onOpenQibla: () -> Unit, onOpenMethod: () -> Unit, onOpenCalendar: () -> Unit, onOpenMonth: () -> Unit, onOpenCall: () -> Unit,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val use24Hours = settings.clock == ClockStyle.Hours24
    PlaceLine(outlook)
    // On a day of Ramadan, by the reader's count, the card of the fast comes before the prayer that is next: it is what the day is about.
    val ramadan = outlook.hijri?.let { hijri -> ramadanOf(outlook, settings.imsakMinutes, HijriConverter.monthLength(hijri.date.year, hijri.date.month, calendar.count)) }
    ramadan?.let { RamadanBlock(it, use24Hours) }
    val nextPrayer = outlook.next?.prayer
    val door = if (soundCall != null && nextPrayer != null) soundDoorWords(soundCall, nextPrayer) else null
    NextPrayerCard(outlook, use24Hours, window, door = door,
        onOpenDoor = { sheets.show(checkNotNull(nextPrayer) { "A sound choice needs a next prayer" }) },
        notice = { CallPermissionNotice(call, onOpenCall) })
    MethodRow(outlook.method, onOpenMethod)
    // The date heads the list of the day it is the date of: the row's own room above and the gap of the page set it apart from the card, and a hairline under it from the times.
    Column(Modifier.fillMaxWidth()) {
        DateHeading(outlook, calendar, onOpenCalendar)
        HairlineDivider()
        DayTimes(outlook, use24Hours)
    }
    // Only a phone that can make a call offers the page; its line says what is on and what the phone still has to allow. It stands right under the times it calls to: at the end of
    // the page, after the night, the month and the qibla, nobody found it.
    if (call != null) {
        HairlineDivider()
        CallRow(call, onOpenCall)
    }
    // The voices stand right under the call they are for, so a reader who wants to hear them first finds them where the call is, with no prayer to choose before.
    if (soundCall != null) {
        HairlineDivider()
        AdhanVoicesRow(soundCall) { sheets.show(null) }
    }
    NightBlock(outlook, use24Hours)
    outlook.notes.forEach { QuranText(PrayerWords.note(it, outlook.method.displayName), typography.caption, color = colors.textSecondary) }
    HairlineDivider()
    MenuRow(PrayerTimesText.theMonth, PrayerMonthWords.rowLine(outlook.day, outlook.hijri?.date, calendar.lead), onOpenMonth, icon = LucideIcons.CalendarDays)
    HairlineDivider()
    val direction = remember(outlook.place) { outlook.place.qiblaBearing() }
    MenuRow(SharedPagesText.qibla, direction?.let { PrayerTimesText.clockwise(it.label) } ?: PrayerTimesText.morePrecisePlace, onOpenQibla, icon = LucideIcons.Compass)
    HairlineDivider()
    QuranText(PrayerWords.methodLine(outlook.place.shownName, outlook.method.displayName), typography.caption, color = colors.textSecondary)
}

// The place on one quiet line over the card. It says where the times are for; the way to change it is the sliders at the top of the page.
@Composable
private fun PlaceLine(outlook: PrayerOutlook.Ready) {
    val colors = QuranTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        LucideIcon(LucideIcons.MapPin, colors.textSecondary, size = IconSize.small)
        QuranText(outlook.place.title, QuranTheme.typography.label, color = colors.textSecondary, modifier = Modifier.semantics { heading() })
    }
}

// The date opens the calendar: it is the line a reader looks at to learn the date, so it is where the calendar is found. The date of the calendar the reader put first is in the ink of the
// page with its weekday, the other one under it with the name of the count the Hijri date is made by. Where the reader's count has no Hijri date the day is one plain line.
@Composable
private fun DateHeading(outlook: PrayerOutlook.Ready, calendar: CalendarSettings, onOpenCalendar: () -> Unit) {
    val lines = DateLines.of(outlook.day, outlook.hijri?.date, calendar.lead)
    val hijri = outlook.hijri
    if (hijri == null) {
        QuranText(lines.headline, QuranTheme.typography.body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(vertical = Spacing.m))
        return
    }
    MenuRow(lines.headline, listOfNotNull(lines.other, PrayerWords.hijriCount(hijri, calendar)).joinToString(" · "), onOpenCalendar)
}

// A day without times: the page says why, and where the sun does not rise or set it offers the times of the 48th parallel, named as that.
@Composable
private fun NoTimesBlock(outlook: PrayerOutlook.Unavailable, control: PrayerControl, onOpenPlace: () -> Unit) {
    val method = control.settings.method
    val words = PrayerWords.noTimes(outlook, method.displayName, parallelAlreadyChosen = control.settings.polar == PolarChoice.Parallel48)
    Column(Modifier.fillMaxWidth().padding(top = Spacing.xl), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        LucideIcon(LucideIcons.Moon, QuranTheme.colors.ornament, size = 40.dp)
        QuranText(words.title, QuranTheme.typography.title, modifier = Modifier.semantics { heading() })
        QuranText(words.body, QuranTheme.typography.body, color = QuranTheme.colors.textSecondary)
        if (words.offersParallel) PrimaryButton(PrayerReasonsText.useParallel, { control.change { it.copy(polar = PolarChoice.Parallel48) } })
        TextButton(PrayerTimesText.anotherPlace, onOpenPlace)
    }
}
