package com.example.quran.entries.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.home.HomeContent
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.entries.AllSurahsContent
import com.example.quran.entries.ScreenWiring
import com.example.quran.entries.dua.DuaContent
import com.example.quran.entries.dua.duaCatalogOrNull
import com.example.quran.entries.home.overview.PrayerOverview
import com.example.quran.entries.home.overview.YoursLine
import com.example.quran.entries.home.overview.YoursOverview
import com.example.quran.entries.prayer.CalendarContent
import com.example.quran.entries.prayer.PrayerTimesContent
import com.example.quran.feature.home.HomeScreen
import com.example.quran.feature.personal.goals.goalGlance
import com.example.quran.navigation.CollectionsPage
import com.example.quran.navigation.HomePicturePage
import com.example.quran.navigation.NotesPage
import com.example.quran.navigation.PrayerCallPage
import com.example.quran.navigation.PrayerMethodPage
import com.example.quran.navigation.PrayerPlacePage
import com.example.quran.navigation.PrayerTimesPage
import com.example.quran.navigation.ReadingGoalPage
import com.example.quran.navigation.SavedAyahs

/** A swipe presents the existing destination. Its own children still open on the app stack. */
@Composable
internal fun ScreenWiring.HomeEntry(onOpenMenu: (Offset) -> Unit) {
    val moment = rememberHomeMoment(prayer, calendar)
    HomeScreen(
        settings = home.settings,
        slides = home.slides,
        sky = moment.sky,
        use24Hours = prayer.settings.clock == ClockStyle.Hours24,
        day = moment.day,
        prayerLine = moment.prayerLine,
        onOpenAllFeatures = onOpenMenu,
        onChangeBackground = { open(HomePicturePage(startOnScene = true)) },
        // The same place as the Continue reading card: the first ayah before the first reading.
        onContinueReading = readingPlace(state.metadata, position) { open(it) }.onOpen,
        onOpenPrayerTimes = { open(PrayerTimesPage) },
        onSlid = { home.change { it.copy(hintSeen = true) } },
        page = { content, close ->
            when (content) {
                HomeContent.Prayer -> PrayerTimesContent(close)
                HomeContent.Quran -> AllSurahsContent(close)
                HomeContent.Calendar -> CalendarContent(close)
                HomeContent.Duas -> DuaContent(close)
                HomeContent.AllFeatures -> MainMenuEntry(state, position, personal, prayer, calendar,
                    platform.today, open = { open(it) }, back = close, duas = duaCatalogOrNull(this), update = update)
                HomeContent.Yours, HomeContent.Nothing -> error("$content has no full Home page")
            }
        },
        overview = { content, expand ->
            when (content) {
                HomeContent.Prayer -> PrayerOverview(prayer, onOpenPrayerTimes = expand,
                    onOpenPlace = { open(PrayerPlacePage) }, onOpenMethod = { open(PrayerMethodPage) },
                    onOpenCall = { open(PrayerCallPage) })
                HomeContent.Yours -> YoursOverview(
                    listOf(
                        YoursLine(LucideIcons.Star, "Saved ayat", countLine(state.favorites.size, "ayah", "ayat", "Nothing saved yet")) { open(SavedAyahs) },
                        YoursLine(LucideIcons.NotebookPen, "Notes", countLine(personal.notes.size, "note", "notes", "No notes yet")) { open(NotesPage) },
                        YoursLine(LucideIcons.Folder, "Collections", countLine(personal.collections.size, "collection", "collections", "No collections yet")) { open(CollectionsPage) },
                        YoursLine(LucideIcons.Target, "Reading goal", goalGlance(personal.goal, personal.readingDays, platform.today()).caption.orEmpty()) { open(ReadingGoalPage) },
                    ),
                )
                else -> error("Only the prayer pill and Yours have compact Home views, got $content")
            }
        },
    )
}

// What the reader keeps, said in a few words: how many, or that there is nothing yet.
private fun countLine(count: Int, one: String, many: String, none: String): String = when (count) {
    0 -> none
    1 -> "1 $one"
    else -> "$count $many"
}
