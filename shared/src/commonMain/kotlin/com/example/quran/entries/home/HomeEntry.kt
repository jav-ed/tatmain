package com.example.quran.entries.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import com.example.quran.core.app.AppState
import com.example.quran.navigation.HomePicturePage
import com.example.quran.navigation.CalendarPage
import com.example.quran.navigation.CollectionsPage
import com.example.quran.navigation.DuaCategoryPage
import com.example.quran.navigation.DuaDetailPage
import com.example.quran.navigation.DuaPage
import com.example.quran.navigation.MainMenu
import com.example.quran.navigation.NotesPage
import com.example.quran.core.app.PersonalState
import com.example.quran.navigation.PrayerCallPage
import com.example.quran.navigation.PrayerMethodPage
import com.example.quran.navigation.PrayerPlacePage
import com.example.quran.navigation.PrayerTimesPage
import com.example.quran.navigation.Reader
import com.example.quran.navigation.ReadingGoalPage
import com.example.quran.navigation.Route
import com.example.quran.navigation.SavedAyahs
import com.example.quran.navigation.SurahList
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.home.HomeContent
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.model.AyahRef
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.home.HomeControl
import com.example.quran.feature.home.HomeScreen
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.entries.home.overview.AllFeaturesOverview
import com.example.quran.entries.home.overview.CalendarOverview
import com.example.quran.entries.home.overview.DuasOverview
import com.example.quran.entries.home.overview.PrayerOverview
import com.example.quran.entries.home.overview.QuranOverview
import com.example.quran.entries.home.overview.RecentPlaceLine
import com.example.quran.entries.home.overview.YoursLine
import com.example.quran.entries.home.overview.YoursOverview
import com.example.quran.feature.personal.goals.goalGlance
import com.example.quran.feature.prayer.PrayerControl

/**
 * The home filled with the app: the picture from the prayer times, the day, the prayer that comes next and the overviews the reader put on the four slides. Like [MainMenuEntry] this
 * is the one place where the home learns about the features, which do not know each other. What a view opens is put on top of the home, so Back returns to it; the button in the head of
 * a view opens its full page the same way ([fullScreen] of the home), and the page of all features is the main menu (Project_Manag/Docs/Design/Home/linker_Home.md).
 */
@Composable
internal fun HomeEntry(
    state: AppState.Ready,
    position: AyahRef?,
    recentPlaces: List<AyahRef>,
    personal: PersonalState,
    prayer: PrayerControl,
    calendar: CalendarControl,
    home: HomeControl,
    today: () -> Long,
    open: (Route) -> Unit,
    /** The checked duas of this build, or null for a build with none: the view of all features has a line for them only when there is something to open. */
    duas: DuaCatalog?,
    onOpenMenu: (Offset) -> Unit,
) {
    val moment = rememberHomeMoment(prayer, calendar)
    val metadata = state.metadata
    HomeScreen(
        settings = home.settings,
        sky = moment.sky,
        use24Hours = prayer.settings.clock == ClockStyle.Hours24,
        day = moment.day,
        prayerLine = moment.prayerLine,
        onOpenAllFeatures = onOpenMenu,
        onChangeBackground = { open(HomePicturePage(startOnScene = true)) },
        onOpenPrayerTimes = { open(PrayerTimesPage) },
        // The full page of each view that has one. Yours is not here: its view already shows all four doors, and each door opens its own page. The duas have theirs only where the build holds them.
        fullScreen = mapOf(
            HomeContent.Prayer to { open(PrayerTimesPage) },
            HomeContent.Quran to { open(SurahList) },
            HomeContent.Calendar to { open(CalendarPage) },
            HomeContent.AllFeatures to { open(MainMenu) },
        ) + if (duas != null) mapOf(HomeContent.Duas to { open(DuaPage) }) else emptyMap(),
        onSlid = { home.change { it.copy(hintSeen = true) } },
        overview = { content ->
            when (content) {
                HomeContent.Prayer -> PrayerOverview(prayer, onOpenPrayerTimes = { open(PrayerTimesPage) }, onOpenPlace = { open(PrayerPlacePage) }, onOpenMethod = { open(PrayerMethodPage) }, onOpenCall = { open(PrayerCallPage) })
                HomeContent.Quran -> QuranOverview(
                    reading = readingPlace(metadata, position, open),
                    onOpenQuran = { open(SurahList) },
                    // The place the card already offers is not offered again as a recent one.
                    recent = recentPlaces.filterNot { it.surah == position?.surah }.take(RECENT_ON_HOME).map { place ->
                        val surah = metadata.surah(place.surah)
                        RecentPlaceLine(surah.transliteratedName, "Ayah ${place.ayah} of ${surah.ayahCount}") { open(Reader(place.surah, place.ayah)) }
                    },
                )
                HomeContent.Calendar -> CalendarOverview(calendar) { open(CalendarPage) }
                HomeContent.Yours -> YoursOverview(
                    listOf(
                        YoursLine(LucideIcons.Star, "Saved ayat", countLine(state.favorites.size, "ayah", "ayat", "Nothing saved yet")) { open(SavedAyahs) },
                        YoursLine(LucideIcons.NotebookPen, "Notes", countLine(personal.notes.size, "note", "notes", "No notes yet")) { open(NotesPage) },
                        YoursLine(LucideIcons.Folder, "Collections", countLine(personal.collections.size, "collection", "collections", "No collections yet")) { open(CollectionsPage) },
                        YoursLine(LucideIcons.Target, "Reading goal", goalGlance(personal.goal, personal.readingDays, today()).caption.orEmpty()) { open(ReadingGoalPage) },
                    ),
                )
                // The choice page offers the duas only where the build holds them, so a saved choice that meets a build without them is a bug of whoever carried it over, and stops here with that reason.
                HomeContent.Duas -> DuasOverview(
                    checkNotNull(duas) { "A slide of the home brings the duas, but this build holds no duas file. The choice can only have been saved by a build that holds one" },
                    metadata,
                    epochDay = today(),
                    onOpenDua = { id -> open(DuaDetailPage(id)) },
                    onOpenTopic = { id -> open(DuaCategoryPage(id)) },
                )
                HomeContent.AllFeatures -> AllFeaturesOverview(readingPlace(metadata, position, open), QURAN_LINE, onOpenQuran = { open(SurahList) }, sections = menuSections(state, personal, prayer, calendar, today, open, duas))
                HomeContent.Nothing -> error("Nothing brings no view, so the home never asks for one")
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

// Three places are enough for a glance: the All surahs page keeps the whole history.
private const val RECENT_ON_HOME = 3
