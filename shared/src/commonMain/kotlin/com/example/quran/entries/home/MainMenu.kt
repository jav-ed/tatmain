package com.example.quran.entries.home

import com.example.quran.feature.settings.about.news.EarlyReleaseNotice
import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.controls.PillButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.example.quran.core.app.AppState
import com.example.quran.core.app.PersonalState
import com.example.quran.navigation.Reader
import com.example.quran.navigation.Route
import com.example.quran.navigation.SettingsPage
import com.example.quran.navigation.SurahList
import com.example.quran.core.calendar.dateLines
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.menu.MainMenuScreen
import com.example.quran.feature.menu.ReadingPlace
import com.example.quran.feature.prayer.PrayerControl

/**
 * The page of all features filled with the app: the lines come from [menuSections] (the same ones the view of all features over the home shows), the page adds the day, the way back to the
 * home and the gear. [open] puts a page on top of the menu.
 */
@Composable
internal fun MainMenuEntry(
    state: AppState.Ready,
    /** Where the reader stopped, or null before the first reading. */
    position: AyahRef?,
    personal: PersonalState,
    prayer: PrayerControl,
    calendar: CalendarControl,
    /** The day it is now, as days since 1970 in the phone's time zone, which the reading goal counts in. */
    today: () -> Long,
    open: (Route) -> Unit,
    /** The way back to the home, under the page. */
    back: () -> Unit,
    /** The checked duas of this build, or null for a build with none: the section has a line only when it has something to open. */
    duas: DuaCatalog? = null,
) {
    val now by rememberNowSeconds(calendar.clock)
    // The day is told with the calendar the reader put first leading and the other beside it; the Gregorian year is left off, the menu says what day it is and not which year.
    val dayLines = remember(calendar.settings, now) { calendar.settings.dateLines(calendar.todayAt(now), gregorianYear = false) }
    EarlyReleaseNotice { onOpenRelease ->
        MainMenuScreen(
            day = dayLines.headline,
            otherDay = dayLines.other,
            reading = readingPlace(state.metadata, position, open),
            quranLine = QURAN_LINE,
            onOpenQuran = { open(SurahList) },
            sections = menuSections(state, personal, prayer, calendar, today, open, duas),
            onOpenSettings = { open(SettingsPage) },
            onOpenHome = back,
            releaseBadge = {
                if (onOpenRelease != null) {
                    PillButton(onOpenRelease, onClickLabel = "About this early release") {
                        QuranText("Early release", QuranTheme.typography.label, color = QuranTheme.colors.accent)
                    }
                }
            },
        )
    }
}

// What the row under the card says about the All surahs page, on the menu and on the home: the row is called "All surahs", so the line says how else the Quran can be entered. It is short on purpose, the
// home shows the row in a panel where a longer line wraps.
internal const val QURAN_LINE = "By juz, hizb or page"

// What the reading card says: the place the reader stopped at, or, before the first reading, the start of the Quran, named as a start. The home shows the same card.
internal fun readingPlace(metadata: QuranMetadata, position: AyahRef?, open: (Route) -> Unit): ReadingPlace {
    val place = position ?: AyahRef(1, 1)
    val surah = metadata.surah(place.surah)
    return ReadingPlace(
        arabicName = surah.arabicName,
        name = surah.transliteratedName,
        line = if (position == null) "Start reading" else "Continue reading · ayah ${place.ayah} of ${surah.ayahCount}",
        progress = if (position == null) 0f else place.ayah.toFloat() / surah.ayahCount,
        onOpen = { open(Reader(place.surah, place.ayah)) },
    )
}
