package com.example.quran.entries

import androidx.compose.runtime.State
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.quran.navigation.BackupPage
import com.example.quran.navigation.CollectionPage
import com.example.quran.navigation.CollectionsPage
import com.example.quran.navigation.NotesPage
import com.example.quran.navigation.Reader
import com.example.quran.navigation.ReadingGoalPage
import com.example.quran.navigation.SavedAyahs
import com.example.quran.core.calendar.dateLines
import com.example.quran.core.time.CalendarDay
import com.example.quran.feature.personal.backup.BackupScreen
import com.example.quran.feature.personal.backup.backupFileName
import com.example.quran.feature.personal.backup.backupSummary
import com.example.quran.feature.personal.collections.CollectionScreen
import com.example.quran.feature.personal.collections.CollectionsScreen
import com.example.quran.feature.personal.goals.ReadingGoalScreen
import com.example.quran.feature.personal.notes.NotesScreen
import com.example.quran.feature.personal.saved.SavedAyahsScreen

/** What the reader owns: the saved ayat, the notes, the collections, the reading goal and the back up. */
internal fun EntryProviderScope<NavKey>.personalEntries(wiring: State<ScreenWiring>) {
    entry<SavedAyahs> {
        with(wiring.value) {
            SavedAyahsScreen(state.metadata, state.favorites, onOpen = { passage -> open(Reader(passage.surah, passage.first.ayah, passage.last.ayah)) }, onRemove = actions.removePassage, onBack = { back() })
        }
    }
    entry<NotesPage> {
        with(wiring.value) {
            NotesScreen(
                metadata = state.metadata,
                notes = personal.notes,
                onOpen = { passage -> open(Reader(passage.surah, passage.first.ayah, passage.last.ayah)) },
                onDelete = actions.deleteNote,
                onBack = { back() },
            )
        }
    }
    entry<CollectionsPage> {
        with(wiring.value) {
            CollectionsScreen(
                collections = personal.collections,
                onOpen = { id -> open(CollectionPage(id)) },
                onCreate = { name -> actions.addCollection(name, null) },
                onBack = { back() },
            )
        }
    }
    entry<CollectionPage> { route ->
        with(wiring.value) {
            CollectionScreen(
                metadata = state.metadata,
                collection = personal.collections.firstOrNull { it.id == route.id },
                onOpen = { passage -> open(Reader(passage.surah, passage.first.ayah, passage.last.ayah)) },
                onRemove = { passage -> actions.removeFromCollection(route.id, passage) },
                onRename = { name -> actions.renameCollection(route.id, name) },
                onDelete = { actions.deleteCollection(route.id) },
                onBack = { back() },
            )
        }
    }
    entry<ReadingGoalPage> {
        with(wiring.value) {
            ReadingGoalScreen(
                metadata = state.metadata,
                goal = personal.goal,
                days = personal.readingDays,
                position = position,
                today = platform.today(),
                weekStart = calendar.settings.weekStart,
                dateText = { day -> calendar.settings.dateLines(CalendarDay.fromEpochDay(day)).inBoth },
                onStart = { perDay, startIndex -> actions.startGoal(perDay, startIndex, platform.today()) },
                onStop = actions.stopGoal,
                onMarkDay = actions.setReadingDay,
                onOpenReader = { place -> open(Reader(place.surah, place.ayah)) },
                onBack = { back() },
                celebrate = state.settings.celebration,
            )
        }
    }
    entry<BackupPage> {
        with(wiring.value) {
            val portable = platform.backupFiles?.portable
            val legacy: @androidx.compose.runtime.Composable (() -> Unit) -> Unit = { leave ->
                BackupScreen(
                    summary = backupSummary(state.favorites.size, personal.highlights.size, personal.notes.size, personal.collections.size, personal.goal != null, personal.savedDuas.size),
                    makeBackup = actions.backupText,
                    shareText = platform.shareText,
                    files = platform.backupFiles,
                    fileName = { backupFileName(platform.today()) },
                    restore = actions.restoreBackup,
                    onBack = leave,
                )
            }
            if (portable != null) portable.Page(state.metadata, state.downloads, { back() }, legacy)
            else legacy { back() }
        }
    }
}
