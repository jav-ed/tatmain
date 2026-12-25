package com.example.quran

import com.example.quran.core.data.TextCheck
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.search.translation.TranslationResults
import com.example.quran.core.personal.HighlightColor
import com.example.quran.core.personal.RestoreResult
import com.example.quran.core.settings.ReadingSizes
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.translations.list.TranslationList
import com.example.quran.viewmodel.AppViewModel
import com.example.quran.core.data.SpokenDownloads

/** What the screens can ask the app to do, in one object, so the wiring in App.kt does not grow with every feature. */
class AppActions(
    val changeSettings: ((ReadingSettings) -> ReadingSettings) -> Unit,
    val savePosition: (AyahRef) -> Unit,
    val toggleFavorite: (AyahRef) -> Unit,
    val savePassage: (SavedPassage) -> Unit,
    val removePassage: (SavedPassage) -> Unit,
    val rememberSearch: (String) -> Unit,
    val clearRecentSearches: () -> Unit,
    val markWelcomed: () -> Unit,
    val checkText: suspend () -> TextCheck,
    val loadTranslation: suspend (String) -> Translation,
    val loadTranslationList: suspend () -> TranslationList,
    val spokenDownloads: SpokenDownloads,
    val searchTranslations: suspend (ids: List<String>, query: String, limit: Int) -> TranslationResults,
    val clearRecentPlaces: () -> Unit,
    val setHighlight: (AyahRef, HighlightColor?) -> Unit,
    val addNote: (SavedPassage, String) -> Unit,
    val editNote: (id: String, body: String) -> Unit,
    val deleteNote: (id: String) -> Unit,
    val addCollection: (name: String, first: SavedPassage?) -> Unit,
    val renameCollection: (id: String, name: String) -> Unit,
    val deleteCollection: (id: String) -> Unit,
    val addToCollection: (id: String, passage: SavedPassage) -> Unit,
    val removeFromCollection: (id: String, passage: SavedPassage) -> Unit,
    val startGoal: (ayahsPerDay: Int, startIndex: Int, today: Long) -> Unit,
    val stopGoal: () -> Unit,
    val setReadingDay: (day: Long, ayahs: Int) -> Unit,
    val setDuaSaved: (duaId: String, saved: Boolean) -> Unit,
    val backupText: suspend () -> String,
    val restoreBackup: suspend (text: String) -> RestoreResult,
) {
    fun zoomText(sizes: ReadingSizes) = changeSettings {
        it.copy(arabicSize = sizes.arabic, translationSize = sizes.translation)
    }
}

/** The actions of the app, made from the parts of the view model, one subject each. */
fun AppViewModel.actions() = AppActions(
    changeSettings = reading::update,
    savePosition = places::savePosition,
    toggleFavorite = saved::toggle,
    savePassage = saved::save,
    removePassage = saved::remove,
    rememberSearch = searches::remember,
    clearRecentSearches = searches::clear,
    markWelcomed = ::markWelcomed,
    checkText = ::checkText,
    loadTranslation = translations::get,
    loadTranslationList = ::translationList,
    spokenDownloads = spokenDownloads,
    searchTranslations = translations::search,
    clearRecentPlaces = places::clearRecent,
    setHighlight = personal::setHighlight,
    addNote = personal::addNote,
    editNote = personal::editNote,
    deleteNote = personal::deleteNote,
    addCollection = personal::addCollection,
    renameCollection = personal::renameCollection,
    deleteCollection = personal::deleteCollection,
    addToCollection = personal::addToCollection,
    removeFromCollection = personal::removeFromCollection,
    startGoal = personal::startGoal,
    stopGoal = personal::stopGoal,
    setReadingDay = personal::setReadingDay,
    setDuaSaved = personal::setDuaSaved,
    backupText = personal::backupText,
    restoreBackup = personal::restoreBackup,
)
