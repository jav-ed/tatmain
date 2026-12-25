package com.example.quran.core.app

import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.text.QuranTextState
import com.example.quran.core.model.SavedPassage
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.ReadingSettings

/** What the whole app needs to draw: nothing until the tables of the Quran and the saved choices are read, then everything; the text of the Quran may come after ([QuranTextState]). */
sealed interface AppState {
    /**
     * The tables of the Quran and the saved choices are still being read. [settings] are the reader's saved choices once they are read (they are small and come first, so the splash is dressed in the reader's own theme and a dark
     * theme never flashes light), or null for the first moments before that.
     */
    data class Loading(val settings: ReadingSettings? = null) : AppState

    class Ready(
        /** The surah, juz and page tables: they ship with the app, so they are there from the first frame and hold no Quran text. */
        val metadata: QuranMetadata,
        /** The Quran text, which comes after the tables: [QuranTextState.Coming] until it is read. */
        val text: QuranTextState,
        val settings: ReadingSettings,
        /** All verified installed translations: the build's files and completed downloads. */
        val translationChoices: List<TranslationChoice>,
        /** The translation matching settings.translationId, or null while it loads or when none is chosen. */
        val translation: Translation?,
        /** The translations of settings.extraTranslationIds that are loaded so far, by id (feature R7). One that is still loading is not in it. */
        val extraTranslations: Map<String, Translation>,
        /** Where the reader stopped last time, read once at launch. Null on the very first launch. */
        val lastPosition: AyahRef?,
        /** The places the reader has saved: ayat and runs of ayat. */
        val favorites: Set<SavedPassage>,
        /** What was searched lately, newest first. */
        val recentSearches: List<String>,
        /** Whether this launch is the very first: nothing was read and the first-run page has not been shown yet. Read once at launch. */
        val firstRun: Boolean,
        /** What the reader can download and the state of each pack, or null where this platform cannot download. */
        val downloads: DownloadCenter?,
    ) : AppState {
        /** The loaded text of a translation shown under the Arabic, the chosen one or one of the more ones, or null while it loads. */
        fun shownTranslation(id: String): Translation? = if (id == settings.translationId) translation else extraTranslations[id]

        /** Stops when the Quran has no such place: a place that does not exist is a bug of the caller or a broken file, and is never kept. */
        fun requireExists(passage: SavedPassage) = check(metadata.contains(passage.first) && metadata.contains(passage.last)) { "$passage does not exist" }

        fun with(
            text: QuranTextState = this.text,
            settings: ReadingSettings = this.settings,
            translation: Translation? = this.translation,
            extraTranslations: Map<String, Translation> = this.extraTranslations,
            favorites: Set<SavedPassage> = this.favorites,
            recentSearches: List<String> = this.recentSearches,
            translationChoices: List<TranslationChoice> = this.translationChoices,
        ) = Ready(metadata, text, settings, translationChoices, translation, extraTranslations, lastPosition, favorites, recentSearches, firstRun, downloads)
    }
}
