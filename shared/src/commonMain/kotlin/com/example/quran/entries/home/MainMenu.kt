package com.example.quran.entries.home

import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.runtime.Composable
import com.example.quran.core.app.AppState
import com.example.quran.core.app.PersonalState
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.menu.MainMenuScreen
import com.example.quran.feature.menu.ReadingPlace
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.settings.about.news.EarlyReleaseNotice
import com.example.quran.navigation.AppNews
import com.example.quran.navigation.Reader
import com.example.quran.navigation.Route
import com.example.quran.navigation.SettingsPage
import com.example.quran.navigation.SurahList

/** The drop and the swipe use this entry, including the same reading position and release note. */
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
    /** A newer published version of the app, or null: About the app then leads with a line to it. */
    update: String?,
) {
    EarlyReleaseNotice(onFeedback = { open(AppNews) }) { onOpenRelease ->
        MainMenuScreen(
            reading = readingPlace(state.metadata, position, open),
            onOpenQuran = { open(SurahList) },
            sections = menuSections(state, personal, prayer, calendar, today, open, duas, onOpenRelease, update),
            onOpenSettings = { open(SettingsPage) },
            onOpenHome = back,
        )
    }
}

internal fun readingPlace(metadata: QuranMetadata, position: AyahRef?, open: (Route) -> Unit): ReadingPlace {
    val place = position ?: AyahRef(1, 1)
    val surah = metadata.surah(place.surah)
    return ReadingPlace(
        arabicName = surah.arabicName,
        name = surah.transliteratedName,
        position = position?.let { SharedPagesText.ayahOf(it.ayah, surah.ayahCount) },
        progress = if (position == null) 0f else place.ayah.toFloat() / surah.ayahCount,
        onOpen = { open(Reader(place.surah, place.ayah)) },
    )
}
