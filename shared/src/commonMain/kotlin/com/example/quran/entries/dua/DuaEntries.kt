package com.example.quran.entries.dua

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.core.dua.DuaCatalogParser
import com.example.quran.entries.ScreenWiring
import com.example.quran.feature.dua.SavedDuas
import com.example.quran.feature.dua.categories.DuaCategoriesScreen
import com.example.quran.feature.dua.requireTopicEmblems
import com.example.quran.feature.dua.list.DuaListScreen
import com.example.quran.feature.dua.page.DuaScreen
import com.example.quran.feature.settings.reading.ReadingSheet
import com.example.quran.navigation.DuaCategoryPage
import com.example.quran.navigation.DuaDetailPage
import com.example.quran.navigation.DuaPage
import com.example.quran.navigation.Reader
import com.example.quran.navigation.SettingsPage

/** The duas section: its categories, the duas of one category and one dua. The section is on the menu only while the build holds a duas file, see [duaCatalogOrNull]. */
internal fun EntryProviderScope<NavKey>.duaEntries(wiring: State<ScreenWiring>) {
    entry<DuaPage> {
        with(wiring.value) {
            DuaCategoriesScreen(
                catalog = duaCatalogOf(this),
                metadata = state.metadata,
                epochDay = platform.today(),
                saved = duaSavedOf(this),
                onOpenDua = { id -> open(DuaDetailPage(id)) },
                onOpenTopic = { id -> open(DuaCategoryPage(id)) },
                onBack = { back() },
            )
        }
    }
    entry<DuaCategoryPage> { route ->
        with(wiring.value) {
            DuaListScreen(duaCatalogOf(this), state.metadata, route.id, onOpen = { id -> open(DuaDetailPage(id)) }, onBack = { back() })
        }
    }
    entry<DuaDetailPage> { route ->
        with(wiring.value) {
            DuaScreen(
                catalog = duaCatalogOf(this),
                metadata = state.metadata,
                startId = route.id,
                layout = state.settings.layout,
                passageText = { passage -> DuaPassageText(state, passage) },
                // The sheet of the reader's own choices belongs to the settings feature and the features never import each other, so it is handed in here, as the reader gets it.
                readingSheet = { onClose -> ReadingSheet(state.settings, state.translationChoices, actions.changeSettings, onOpenSettings = { onClose(); open(SettingsPage) }, onClose = onClose) },
                listening = duaListeningOf(this),
                sharing = duaSharingOf(this),
                saved = duaSavedOf(this),
                onOpenInReader = { passage -> open(Reader(passage.surah, passage.first.ayah, passage.last.ayah)) },
                onOpenTopic = { id -> backOrOpen(DuaCategoryPage(id)) },
                onBack = { back() },
            )
        }
    }
}

// What the reader saved of the duas, for the pages: the ids from the reader's own data, the newest first, and the way to save a dua or take one out.
private fun duaSavedOf(wiring: ScreenWiring): SavedDuas = SavedDuas(wiring.personal.savedDuas, wiring.actions.setDuaSaved)

/**
 * The checked catalog of the build's duas file, against the structure of the Quran the app holds, or null for a build that holds no duas file: the page of all features then has no line
 * for the section. A broken file stops the app here with the row that is wrong; the file is checked before it is shipped, so this is a bug of the build.
 */
@Composable
internal fun duaCatalogOrNull(wiring: ScreenWiring): DuaCatalog? {
    val file = wiring.platform.duasFile ?: return null
    val metadata = wiring.state.metadata
    // Every topic needs its emblem at load: a topic the app has not drawn an emblem for stops here with its id, not later in a tile.
    return remember(file, metadata) { DuaCatalogParser.parse(file, metadata).also(::requireTopicEmblems) }
}

// A page of the section opened by a build with no duas file is a bug of whoever opened it, and stops with that message; the menu does not offer the section then.
@Composable
private fun duaCatalogOf(wiring: ScreenWiring): DuaCatalog =
    checkNotNull(duaCatalogOrNull(wiring)) { "A page of the duas section was opened, but this build holds no duas file" }
