package com.example.quran.entries.home

import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.HomeText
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
                        YoursLine(LucideIcons.Star, SharedPagesText.savedAyat, HomeText.savedCount(state.favorites.size)) { open(SavedAyahs) },
                        YoursLine(LucideIcons.NotebookPen, SharedPagesText.notes, HomeText.notesCount(personal.notes.size)) { open(NotesPage) },
                        YoursLine(LucideIcons.Folder, SharedPagesText.collections, HomeText.collectionsCount(personal.collections.size)) { open(CollectionsPage) },
                        YoursLine(LucideIcons.Target, SharedPagesText.readingGoal, goalGlance(personal.goal, personal.readingDays, platform.today()).caption.orEmpty()) { open(ReadingGoalPage) },
                    ),
                )
                else -> error("Only the prayer pill and Yours have compact Home views, got $content")
            }
        },
    )
}
