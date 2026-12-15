package com.example.quran.entries.home

import androidx.compose.runtime.State
import androidx.compose.ui.geometry.Offset
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.quran.navigation.HomePage
import com.example.quran.navigation.HomePicturePage
import com.example.quran.navigation.HomeSettingsPage
import com.example.quran.navigation.HomeSlidePage
import com.example.quran.core.home.HomeContent
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.entries.ScreenWiring
import com.example.quran.entries.dua.duaCatalogOrNull
import com.example.quran.feature.home.settings.picture.HomePictureScreen
import com.example.quran.feature.home.settings.HomeSettingsScreen
import com.example.quran.feature.home.settings.HomeSlideScreen

/** The home and the pages of its choices: the picture, and what each slide brings. */
internal fun EntryProviderScope<NavKey>.homeEntries(wiring: State<ScreenWiring>, onOpenMenu: (Offset) -> Unit) {
    entry<HomePage> {
        with(wiring.value) { HomeEntry(state, position, recentPlaces, personal, prayer, calendar, home, platform.today, open = { open(it) }, duas = duaCatalogOrNull(this), onOpenMenu = onOpenMenu) }
    }
    entry<HomeSettingsPage> {
        with(wiring.value) {
            // The small home of the page is drawn with the moment of the home: its sky, its day and its pill at the bottom.
            val moment = rememberHomeMoment(prayer, calendar)
            HomeSettingsScreen(home, moment.sky, moment.day, moment.prayerLine, onOpenPicture = { open(HomePicturePage()) }, onOpenSlide = { open(HomeSlidePage(it)) }, onBack = { back() })
        }
    }
    entry<HomePicturePage> { route ->
        with(wiring.value) {
            // The page shows the home itself, so it is given the moment of the home: its sky, its day and its line at the bottom.
            val moment = rememberHomeMoment(prayer, calendar)
            HomePictureScreen(home, moment.sky, moment.day, moment.prayerLine, use24Hours = prayer.settings.clock == ClockStyle.Hours24, downloads = state.downloads,
                startOnScene = route.startOnScene, onBack = { back() })
        }
    }
    entry<HomeSlidePage> { route ->
        with(wiring.value) {
            // The duas are a choice only where the build holds them.
            val hasDuas = duaCatalogOrNull(this) != null
            HomeSlideScreen(route.direction, home, offered = HomeContent.entries.filter { it != HomeContent.Duas || hasDuas }, onBack = { back() })
        }
    }
}
