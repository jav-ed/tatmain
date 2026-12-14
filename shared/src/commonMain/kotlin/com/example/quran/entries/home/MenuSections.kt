package com.example.quran.entries.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.example.quran.core.app.AppState
import com.example.quran.core.app.PersonalState
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.core.model.Glance
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.calendar.calendarGlance
import com.example.quran.feature.menu.MenuLine
import com.example.quran.feature.menu.MenuMark
import com.example.quran.feature.menu.MenuSection
import com.example.quran.feature.personal.goals.goalGlance
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.prayerGlance
import com.example.quran.navigation.CalendarPage
import com.example.quran.navigation.CollectionsPage
import com.example.quran.navigation.DuaPage
import com.example.quran.navigation.NotesPage
import com.example.quran.navigation.PrayerTimesPage
import com.example.quran.navigation.ReadingGoalPage
import com.example.quran.navigation.Route
import com.example.quran.navigation.SavedAyahs
import com.example.quran.resources.Res
import com.example.quran.resources.prayer_figure

/**
 * The features of the app as lines of the page of all features: which lines there are, in which section and order, and what each says now. The page and the view that brings the same
 * features over the home are both made from this, and the features do not know each other, so this is the one place where a feature is put on the menu: **a new feature is one more
 * [MenuLine] here**, in the section it belongs to, with a glance of its own when it has something to say. Settings and housekeeping (downloads, back up) are not features and are never
 * lines: they live behind the gear (Project_Manag/Docs/Design/Navigation/linker_Navigation.md). [open] puts a page on top. [duas] are the checked duas of this build, or null for a build
 * with none: the section has a line only when it has something to open.
 */
@Composable
internal fun menuSections(
    state: AppState.Ready,
    personal: PersonalState,
    prayer: PrayerControl,
    calendar: CalendarControl,
    /** The day it is now, as days since 1970 in the phone's time zone, which the reading goal counts in. */
    today: () -> Long,
    open: (Route) -> Unit,
    duas: DuaCatalog?,
): List<MenuSection> {
    // The lines that tell the time follow the minute, the others follow what the reader keeps.
    val now by rememberNowSeconds(calendar.clock)
    val prayerNow = remember(prayer.settings, prayer.calendar, now) { prayerGlance(prayer, now) }
    val calendarNow = remember(calendar.settings, now) { calendarGlance(calendar, now) }
    return listOf(
        MenuSection(
            "Today",
            listOf(
                MenuLine(MenuMark.Picture(Res.drawable.prayer_figure), "Prayer times", prayerNow, live = true) { open(PrayerTimesPage) },
                MenuLine(LucideIcons.CalendarDays, "Calendar", calendarNow) { open(CalendarPage) },
            ) + listOfNotNull(duas?.let { MenuLine(LucideIcons.HandHeart, "Duas", Glance(caption = "Each with the places it comes from", figure = it.duas.size.toString())) { open(DuaPage) } }),
        ),
        MenuSection(
            "Yours",
            listOf(
                MenuLine(LucideIcons.Star, "Saved ayat", countGlance(state.favorites.size)) { open(SavedAyahs) },
                MenuLine(LucideIcons.NotebookPen, "Notes", countGlance(personal.notes.size)) { open(NotesPage) },
                MenuLine(LucideIcons.Folder, "Collections", countGlance(personal.collections.size)) { open(CollectionsPage) },
                MenuLine(LucideIcons.Target, "Reading goal", goalGlance(personal.goal, personal.readingDays, today())) { open(ReadingGoalPage) },
            ),
        ),
        MenuSection(
            "About the app",
            listOf(MenuLine(LucideIcons.MessageCircle, com.example.quran.feature.settings.about.news.APP_NEWS_TITLE, Glance(caption = "Report a bug or suggest an improvement")) {
                open(com.example.quran.navigation.AppNews)
            }),
        ),
    )
}

// How many of something the reader keeps. Nothing kept is said by silence, so the menu of a new reader is not a column of zeros.
private fun countGlance(count: Int): Glance = if (count == 0) Glance() else Glance(figure = count.toString())
