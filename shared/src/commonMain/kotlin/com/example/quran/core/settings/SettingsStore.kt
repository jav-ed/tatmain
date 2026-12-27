package com.example.quran.core.settings

import com.example.quran.core.language.words.InterfaceLanguage
import com.example.quran.core.design.signature.WelcomeScene
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.quran.core.audio.AfterSurah
import com.example.quran.core.audio.PlaybackSpeed
import com.example.quran.core.audio.RepeatTimes
import com.example.quran.core.audio.spoken.ListenTo
import com.example.quran.core.audio.Reciters
import com.example.quran.core.calendar.CalendarSettingsStore
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.typography.ArabicFont
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.design.typography.LineSpacing
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.home.HomeSettingsStore
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlinx.coroutines.flow.first
import com.example.quran.core.prayer.PrayerSettingsStore
import com.example.quran.core.prayer.call.CallSettingsStore
import okio.Path.Companion.toPath

/**
 * Keeps the reader's choices, last position, recent places and recent searches on the device (a small preferences file, nothing leaves it).
 *
 * Choices are stored under plain keys, enums by their constant name, so renaming an enum constant means
 * writing a migration. Nothing saved yet is the first launch and gives the defaults. A file that holds only
 * some of the settings, or a name or a number that no longer fits, is broken data: loading stops with an
 * error instead of quietly choosing something else. A setting added in a later version has to say here
 * how readers who saved before it get its value: the background and its movement, and following the system
 * with its two themes, the reciter, how the player plays (and how a range repeats), the marks, the digits, the line spacing, the reading aids, the Latin fonts and the translations shown under the chosen one (all added after the first release of this file) take their defaults when the file does
 * not have them yet (a file without following does not follow and holds Light and Dark), and nothing else does. A file still on the default before Ink moves to Ink once.
 *
 * One file must have one store in the whole process, so the platform apps create it once.
 */
class SettingsStore(internal val dataStore: DataStore<Preferences>) {
    val updates = com.example.quran.core.release.UpdateStore(dataStore)
    val feedback = com.example.quran.core.contact.FeedbackStore(dataStore)
    val translationSizes = com.example.quran.core.settings.translation.TranslationSizeStore(dataStore)
    val loudness = com.example.quran.core.audio.loudness.LoudnessStore(dataStore)
    val listening = com.example.quran.core.audio.resting.ListeningStore(dataStore)
    val closedUpdates = com.example.quran.core.updates.ClosedUpdates(dataStore)
    val offeredTranslations = com.example.quran.core.settings.translation.OfferedTranslations(dataStore)
    val downloads = com.example.quran.core.download.policy.DownloadSettingsStore(dataStore)

    /** The asks about missing downloads the reader declined with "Not now", kept in this same file under a key of their own. */
    val needs = com.example.quran.core.download.need.NeedMemoryStore(dataStore)

    /** The prayer times choices, kept in this same file under keys of their own. */
    val prayer = PrayerSettingsStore(dataStore)

    /** The choices for the call to prayer (a notice at each prayer, a reminder before), kept in this same file under keys of their own. */
    val call = CallSettingsStore(dataStore)

    /** The choices of the Islamic calendar (the way of counting, the adjustment, the first day of the week), kept in this same file under keys of their own. */
    val calendar = CalendarSettingsStore(dataStore)
    val calendarNotices = com.example.quran.core.calendar.notices.CalendarNoticeStore(dataStore)

    /** The choices of the home (starting picture, what each slide brings), kept in this same file under keys of their own. */
    val home = HomeSettingsStore(dataStore)

    /** The look of the adhan screen (its scene, its effects, the meaning under the phrase), kept in this same file under keys of its own. */
    val adhanLook = com.example.quran.core.prayer.adhan.look.AdhanLookStore(dataStore)

    suspend fun load(): SavedState {
        val saved = dataStore.data.first()
        return SavedState(settings = readSettings(saved), lastPosition = readPosition(saved), legacyFavorites = readLegacyFavorites(saved), recentSearches = readRecentSearches(saved), welcomed = saved[WELCOMED] == true, recentPlaces = readRecentPlaces(saved))
    }

    suspend fun saveSettings(settings: ReadingSettings) {
        dataStore.edit { saved ->
            saved[LAYOUT] = settings.layout.name
            // Nothing is kept while the reader follows the phone.
            settings.interfaceLanguage?.let { saved[INTERFACE_LANGUAGE] = it.name } ?: saved.remove(INTERFACE_LANGUAGE)
            saved[ARABIC_FONT] = settings.arabicFont.name
            saved[INTERFACE_FONT] = settings.interfaceFont.name
            saved[TRANSLATION_FONT] = settings.translationFont.name
            saved[ARABIC_SIZE] = settings.arabicSize
            saved[TRANSLATION_SIZE] = settings.translationSize
            saved[THEME] = settings.theme.name
            saved[FOLLOW_SYSTEM] = settings.followSystem
            saved[LIGHT_THEME] = settings.lightTheme.name
            saved[DARK_THEME] = settings.darkTheme.name
            saved[TRANSLATION_ID] = settings.translationId ?: NO_TRANSLATION
            // An empty list is the usual state: one translation. Stored one per line, an id has no line breaks.
            saved[EXTRA_TRANSLATION_IDS] = settings.extraTranslationIds.joinToString("\n")
            saved[BACKGROUND] = settings.background.name
            saved[ANIMATE_BACKGROUND] = settings.animateBackground
            saved[PLAY_ON_SURAH_ROWS] = settings.playOnSurahRows
            saved[RECITER] = settings.reciterId
            saved[AFTER_SURAH] = settings.afterSurah.name
            saved[REPEAT_EACH] = settings.repeatEach.name
            saved[REPEAT_RANGE] = settings.repeatRange.name
            saved[SPEED] = settings.speed.name
            saved[LISTEN_TO] = settings.listenTo.name
            // Nothing is kept while the listener has not picked a voice: it then follows the translation they read.
            settings.translationVoiceId?.let { saved[TRANSLATION_VOICE] = it } ?: saved.remove(TRANSLATION_VOICE)
            saved[USED_VOICES] = settings.usedVoiceIds.joinToString("\n")
            // An empty set is a chosen state (no marks), and stays different from nothing saved yet.
            saved[MARKS] = settings.marks.map { it.name }.toSet()
            saved[DIGITS] = settings.digits.name
            saved[LINE_SPACING] = settings.lineSpacing.name
            saved[KEEP_SCREEN_ON] = settings.keepScreenOn
            saved[AUTO_SCROLL] = settings.autoScroll.name
            saved[FOCUS_MODE] = settings.focusMode
            saved[EXPLANATIONS_OPEN] = settings.explanationsOpen
            saved[TOUCH_FEEDBACK] = settings.touchFeedback
            saved[PLAYER_SCENE] = settings.playerScene
            saved.saveSelector(settings.quickSelector)
            saved[CELEBRATION] = settings.celebration
            saved[WELCOME_SCENE] = settings.welcomeScene.name
            saved[INK_IS_DEFAULT] = true
            saved[GOING_ON_IS_DEFAULT] = true
        }
    }

    /** Takes the saved places out of this file once the database has them (see [SavedState.legacyFavorites]). */
    suspend fun clearLegacyFavorites() {
        dataStore.edit { saved -> saved.remove(FAVORITES) }
    }

    /** The recent searches replace what was saved before. They are stored one per line, a search field has no line breaks. */
    suspend fun saveRecentSearches(searches: List<String>) {
        dataStore.edit { saved -> saved[RECENT_SEARCHES] = searches.joinToString("\n") }
    }

    /** The history of places replaces what was saved before. They are stored one per line as `surah:ayah`. */
    suspend fun saveRecentPlaces(places: List<AyahRef>) {
        dataStore.edit { saved -> saved[RECENT_PLACES] = places.joinToString("\n") }
    }

    /** Remembers that the first-run page was shown. Nothing saved is the first launch, so the page is shown until this is written. */
    suspend fun saveWelcomed() {
        dataStore.edit { saved -> saved[WELCOMED] = true }
    }

    suspend fun savePosition(position: AyahRef) {
        dataStore.edit { saved ->
            saved[LAST_SURAH] = position.surah
            saved[LAST_AYAH] = position.ayah
        }
    }

    private fun readSettings(saved: Preferences): ReadingSettings {
        val present = SETTING_KEYS.count { it in saved }
        if (present == 0) return ReadingSettings()
        check(present == SETTING_KEYS.size) { "The saved reading settings are incomplete ($present of ${SETTING_KEYS.size} values)" }

        val read = ReadingSettings(
            interfaceLanguage = saved[INTERFACE_LANGUAGE]?.let(InterfaceLanguage::valueOf),
            layout = ReaderLayout.valueOf(saved[LAYOUT]!!),
            // A style taken out of the choice (King Fahd Indo-Pak, 2026-12-03) is read as the one that replaces it.
            arabicFont = ArabicFont.fromSaved(saved[ARABIC_FONT]!!),
            // The migration for files saved before the Latin fonts could be chosen: the system font, as it always was.
            interfaceFont = saved[INTERFACE_FONT]?.let(LatinFont::valueOf) ?: ReadingSettings().interfaceFont,
            translationFont = saved[TRANSLATION_FONT]?.let(LatinFont::valueOf) ?: ReadingSettings().translationFont,
            arabicSize = saved[ARABIC_SIZE]!!,
            translationSize = saved[TRANSLATION_SIZE]!!,
            theme = AppTheme.valueOf(saved[THEME]!!),
            translationId = saved[TRANSLATION_ID]!!.takeIf { it != NO_TRANSLATION },
            // The migration for files saved before several translations could be shown, see the class comment.
            extraTranslationIds = saved[EXTRA_TRANSLATION_IDS]?.lines()?.filter { it.isNotBlank() } ?: ReadingSettings().extraTranslationIds,
            // The migration for files saved before following the system existed, see the class comment.
            // Such a file carried one theme and did not follow; Light and Dark were the two of that time.
            followSystem = saved[FOLLOW_SYSTEM] ?: false,
            lightTheme = saved[LIGHT_THEME]?.let(AppTheme::valueOf) ?: AppTheme.Light,
            darkTheme = saved[DARK_THEME]?.let(AppTheme::valueOf) ?: AppTheme.Dark,
            // The migration for files saved before backgrounds existed, see the class comment.
            background = saved[BACKGROUND]?.let(ReaderBackground::valueOf) ?: ReadingSettings().background,
            animateBackground = saved[ANIMATE_BACKGROUND] ?: ReadingSettings().animateBackground,
            playOnSurahRows = saved[PLAY_ON_SURAH_ROWS] ?: ReadingSettings().playOnSurahRows,
            // The migration for files saved before audio existed, see the class comment.
            reciterId = saved[RECITER]?.let(Reciters::currentId) ?: ReadingSettings().reciterId,
            // The migration for files saved before the player had a mode, see the class comment.
            afterSurah = readAfterSurah(saved),
            repeatEach = saved[REPEAT_EACH]?.let(RepeatTimes::valueOf) ?: ReadingSettings().repeatEach,
            repeatRange = saved[REPEAT_RANGE]?.let(RepeatTimes::valueOf) ?: ReadingSettings().repeatRange,
            speed = saved[SPEED]?.let(PlaybackSpeed::valueOf) ?: ReadingSettings().speed,
            // The migration for files saved before a translation could be heard: the recitation alone, as it always was.
            listenTo = saved[LISTEN_TO]?.let(ListenTo::valueOf) ?: ReadingSettings().listenTo,
            // en.walk was the English voice of the test builds before 2026-12-23; a saved choice of it must not stop the app.
            translationVoiceId = saved[TRANSLATION_VOICE]?.let { if (it == "en.walk") "en.rwwad" else it },
            usedVoiceIds = saved[USED_VOICES]?.lines()?.filter { it.isNotBlank() } ?: ReadingSettings().usedVoiceIds,
            // The migration for files saved before the marks and the digits existed, see the class comment.
            marks = saved[MARKS]?.map(ReaderMark::valueOf)?.toSet() ?: ReadingSettings().marks,
            digits = saved[DIGITS]?.let(NumberDigits::valueOf) ?: ReadingSettings().digits,
            // The migration for files saved before the line spacing existed, see the class comment.
            lineSpacing = saved[LINE_SPACING]?.let(LineSpacing::valueOf) ?: ReadingSettings().lineSpacing,
            // The migration for files saved before the reading aids existed, see the class comment.
            keepScreenOn = saved[KEEP_SCREEN_ON] ?: ReadingSettings().keepScreenOn,
            autoScroll = saved[AUTO_SCROLL]?.let(AutoScrollSpeed::valueOf) ?: ReadingSettings().autoScroll,
            focusMode = saved[FOCUS_MODE] ?: ReadingSettings().focusMode,
            // The migration for files saved before a translation came with explanations: they open one by one.
            explanationsOpen = saved[EXPLANATIONS_OPEN] ?: ReadingSettings().explanationsOpen,
            // The migration for files saved before the touch feedback existed: it is on, like a phone's own keys.
            touchFeedback = saved[TOUCH_FEEDBACK] ?: ReadingSettings().touchFeedback,
            // The migration for files saved before the scene in the player existed: it shows, as the owner chose it.
            playerScene = saved[PLAYER_SCENE] ?: ReadingSettings().playerScene,
            quickSelector = saved.selectorChoice(),
            // The migration for files saved before the celebration existed: it is off.
            celebration = saved[CELEBRATION] ?: ReadingSettings().celebration,
            // Installations from before the scene picker start with Still water.
            welcomeScene = saved[WELCOME_SCENE]?.let(WelcomeScene::valueOf) ?: WelcomeScene.Water,
        )
        // Ink became the default (owner, 2026-12-11): a file still on the default before it takes Ink once. The mark is written with every save, so a reader who picks Light afterwards keeps it.
        // A reader who had picked Light on purpose looks the same and moves too.
        val onOldDefault = saved[INK_IS_DEFAULT] != true && !read.followSystem && read.theme == AppTheme.Light && read.lightTheme == AppTheme.Light && read.darkTheme == AppTheme.Dark
        if (!onOldDefault) return read
        val now = ReadingSettings()
        return read.copy(theme = now.theme, followSystem = now.followSystem, lightTheme = now.lightTheme, darkTheme = now.darkTheme)
    }

    // Going on became the default (owner, 2026-12-22). "Stop" was saved with every other choice before that, so a file without the mark says nothing about what the listener
    // wants and goes on once. A Stop picked afterwards stays. A listener who had picked Stop on purpose looks the same and moves too.
    private fun readAfterSurah(saved: Preferences): AfterSurah {
        val read = saved[AFTER_SURAH]?.let(AfterSurah::valueOf) ?: return ReadingSettings().afterSurah
        return if (read == AfterSurah.Stop && saved[GOING_ON_IS_DEFAULT] != true) ReadingSettings().afterSurah else read
    }

    // Saved places that older versions kept here, stored as "surah:ayah" or "surah:first-last" words in a set. None is the normal state.
    // A word that is neither is broken data and stops the load.
    private fun readLegacyFavorites(saved: Preferences): Set<SavedPassage> = (saved[FAVORITES] ?: emptySet()).map(SavedPassage::parse).toSet()

    // No history yet is the normal first state.
    private fun readRecentPlaces(saved: Preferences): List<AyahRef> = saved[RECENT_PLACES]?.lines()?.filter { it.isNotBlank() }?.map(::parsePlace) ?: emptyList()

    // Nothing searched yet is the normal first state.
    private fun readRecentSearches(saved: Preferences): List<String> = saved[RECENT_SEARCHES]?.lines()?.filter { it.isNotBlank() } ?: emptyList()

    private fun readPosition(saved: Preferences): AyahRef? {
        val surah = saved[LAST_SURAH]
        val ayah = saved[LAST_AYAH]
        if (surah == null && ayah == null) return null
        check(surah != null && ayah != null) { "The saved position is incomplete" }
        return AyahRef(surah, ayah)
    }

    private companion object {
        val LAYOUT = stringPreferencesKey("layout")
        val INTERFACE_LANGUAGE = stringPreferencesKey("interface_language")
        val ARABIC_FONT = stringPreferencesKey("arabic_font")
        val INTERFACE_FONT = stringPreferencesKey("interface_font")
        val TRANSLATION_FONT = stringPreferencesKey("translation_font")
        val ARABIC_SIZE = floatPreferencesKey("arabic_size")
        val TRANSLATION_SIZE = floatPreferencesKey("translation_size")
        val THEME = stringPreferencesKey("theme")
        val TRANSLATION_ID = stringPreferencesKey("translation_id")
        val EXTRA_TRANSLATION_IDS = stringPreferencesKey("extra_translation_ids")
        val FOLLOW_SYSTEM = booleanPreferencesKey("follow_system")
        val LIGHT_THEME = stringPreferencesKey("light_theme")
        val DARK_THEME = stringPreferencesKey("dark_theme")
        val BACKGROUND = stringPreferencesKey("background")
        val ANIMATE_BACKGROUND = booleanPreferencesKey("animate_background")
        val PLAY_ON_SURAH_ROWS = booleanPreferencesKey("play_on_surah_rows")
        val RECITER = stringPreferencesKey("reciter")
        val AFTER_SURAH = stringPreferencesKey("after_surah")
        val REPEAT_EACH = stringPreferencesKey("repeat_each")
        val REPEAT_RANGE = stringPreferencesKey("repeat_range")
        val SPEED = stringPreferencesKey("speed")
        val LISTEN_TO = stringPreferencesKey("listen_to")
        val USED_VOICES = stringPreferencesKey("used_voices")
        val TRANSLATION_VOICE = stringPreferencesKey("translation_voice")
        val MARKS = stringSetPreferencesKey("marks")
        val DIGITS = stringPreferencesKey("digits")
        val LINE_SPACING = stringPreferencesKey("line_spacing")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val AUTO_SCROLL = stringPreferencesKey("auto_scroll")
        val FOCUS_MODE = booleanPreferencesKey("focus_mode")
        val EXPLANATIONS_OPEN = booleanPreferencesKey("explanations_open")
        val TOUCH_FEEDBACK = booleanPreferencesKey("touch_feedback")
        val PLAYER_SCENE = booleanPreferencesKey("player_scene")
        val CELEBRATION = booleanPreferencesKey("celebration")
        val INK_IS_DEFAULT = booleanPreferencesKey("ink_is_default")
        val GOING_ON_IS_DEFAULT = booleanPreferencesKey("going_on_is_default")
        val FAVORITES = stringSetPreferencesKey("favorites")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
        val WELCOME_SCENE = stringPreferencesKey("welcome_scene")
        val WELCOMED = booleanPreferencesKey("welcomed")
        val RECENT_PLACES = stringPreferencesKey("recent_places")
        val LAST_SURAH = intPreferencesKey("last_surah")
        val LAST_AYAH = intPreferencesKey("last_ayah")

        val SETTING_KEYS = listOf(LAYOUT, ARABIC_FONT, ARABIC_SIZE, TRANSLATION_SIZE, THEME, TRANSLATION_ID)

        // "No translation" is a chosen state, stored as this word because a preference cannot hold null.
        // Translation ids are language codes and names (en.sahih), so no id can be this word.
        const val NO_TRANSLATION = "none"
    }
}

/** The store for the preferences file at [filePath], the same file path must be used only once per process. */
fun createSettingsStore(filePath: String): SettingsStore =
    SettingsStore(PreferenceDataStoreFactory.createWithPath(produceFile = { filePath.toPath() }))
