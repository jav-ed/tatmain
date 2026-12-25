package com.example.quran.entries.home

import com.example.quran.core.language.words.SharedPagesText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler
import com.example.quran.core.app.AppState
import com.example.quran.core.app.PersonalState
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.core.model.words.Glance
import com.example.quran.core.release.releasePage
import com.example.quran.core.prayer.qibla.qiblaBearing
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.calendar.calendarGlance
import com.example.quran.feature.menu.MenuLine
import com.example.quran.feature.menu.MenuMark
import com.example.quran.feature.menu.MenuSections
import com.example.quran.feature.personal.goals.goalGlance
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.feature.prayer.prayerGlance
import com.example.quran.feature.settings.about.news.UPDATE_LINK
import com.example.quran.feature.settings.about.news.updateReady
import com.example.quran.navigation.AppNews
import com.example.quran.navigation.CalendarPage
import com.example.quran.navigation.CollectionsPage
import com.example.quran.navigation.DuaPage
import com.example.quran.navigation.NotesPage
import com.example.quran.navigation.PrayerTimesPage
import com.example.quran.navigation.QiblaPage
import com.example.quran.navigation.ReadingGoalPage
import com.example.quran.navigation.Route
import com.example.quran.navigation.SavedAyahs
import com.example.quran.resources.Res
import com.example.quran.resources.prayer_figure

/** Own the order and routes here. Both ways into Overview share this list and one clock. */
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
    onOpenRelease: (() -> Unit)?,
    update: String?,
): MenuSections {
    val uriHandler = LocalUriHandler.current
    // The lines that tell the time follow the minute, the others follow what the reader keeps.
    val now by rememberNowSeconds(calendar.clock)
    val prayerNow = remember(prayer.settings, prayer.calendar, now) { prayerGlance(prayer, now) }
    val calendarNow = remember(calendar.settings, now) { calendarGlance(calendar, now) }
    val bearing = remember(prayer.settings.place) { prayer.settings.place?.qiblaBearing() }
    return MenuSections(
        qibla = MenuLine(LucideIcons.Compass, SharedPagesText.qibla, Glance(figure = bearing?.label)) { open(QiblaPage) },
        prayer = MenuLine(MenuMark.Picture(Res.drawable.prayer_figure), SharedPagesText.prayerTimes, prayerNow) { open(PrayerTimesPage) },
        calendar = MenuLine(LucideIcons.CalendarDays, SharedPagesText.calendar, calendarNow) { open(CalendarPage) },
        duas = duas?.let {
            MenuLine(LucideIcons.HandHeart, SharedPagesText.duas, Glance(figure = it.duas.size.toString())) { open(DuaPage) }
        },
        yours = listOf(
            MenuLine(LucideIcons.Star, SharedPagesText.savedAyat, countGlance(state.favorites.size)) { open(SavedAyahs) },
            MenuLine(LucideIcons.NotebookPen, SharedPagesText.notes, countGlance(personal.notes.size)) { open(NotesPage) },
            MenuLine(LucideIcons.Folder, SharedPagesText.collections, countGlance(personal.collections.size)) { open(CollectionsPage) },
            MenuLine(LucideIcons.Target, SharedPagesText.readingGoal, goalGlance(personal.goal, personal.readingDays, today())) { open(ReadingGoalPage) },
        ),
        about = buildList {
            if (update != null) {
                add(MenuLine(LucideIcons.Download, updateReady(update), Glance(caption = UPDATE_LINK)) {
                    uriHandler.openUri("https://${releasePage(update)}")
                })
            }
            add(MenuLine(LucideIcons.MessageCircle, SharedPagesText.feedback) { open(AppNews) })
            if (onOpenRelease != null) add(MenuLine(LucideIcons.ScrollText, SharedPagesText.aboutThisRelease, onOpen = onOpenRelease))
        },
    )
}

// How many of something the reader keeps. Nothing kept is said by silence, so the menu of a new reader is not a column of zeros.
private fun countGlance(count: Int): Glance = if (count == 0) Glance() else Glance(figure = count.toString())
