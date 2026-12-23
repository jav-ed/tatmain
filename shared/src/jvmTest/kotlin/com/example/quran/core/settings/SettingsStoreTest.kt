package com.example.quran.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.quran.core.design.components.controls.seek.selector.SelectorStyle
import com.example.quran.core.design.components.controls.seek.selector.SelectorBackground
import com.example.quran.core.design.components.controls.seek.selector.SelectorChoice
import com.example.quran.core.audio.AfterSurah
import com.example.quran.core.audio.PlaybackSpeed
import com.example.quran.core.design.typography.LatinFont
import com.example.quran.core.design.typography.LineSpacing
import com.example.quran.core.design.typography.NumberDigits
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.RepeatTimes
import com.example.quran.core.settings.AutoScrollSpeed
import com.example.quran.core.design.theme.AppTheme
import com.example.quran.core.design.typography.ArabicFont
import com.example.quran.core.design.backdrop.ReaderBackground
import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** The saved choices: what is written comes back, a first launch gives the defaults, broken data stops the load. */
class SettingsStoreTest {
    private fun newDataStore(): DataStore<Preferences> {
        val file = File.createTempFile("reading", ".preferences_pb").apply { delete(); deleteOnExit() }
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }

    @Test
    fun anExistingBookmarkKeepsTheMosqueAndTheThreeBackgroundChoicesAreIndependent() = runBlocking {
        val data = newDataStore()
        val store = SettingsStore(data)
        store.saveSettings(ReadingSettings())
        data.edit {
            it.remove(stringPreferencesKey("quick_ayah_preset"))
            it[stringPreferencesKey("quick_ayah_selector")] = "Bookmark"
        }
        val old = store.load().settings
        assertEquals(SelectorChoice(SelectorStyle.Dusk), old.quickSelector)
        assertEquals(SelectorBackground.Mosque, old.quickSelector.background)
        val custom = old.quickSelector.withBackground(SelectorBackground.Dunes)
            .copy(style = SelectorStyle.Horizon).withBackground(SelectorBackground.Olive)
            .copy(style = SelectorStyle.Bookmark).withBackground(SelectorBackground.Coast)
        store.saveSettings(old.copy(quickSelector = custom))
        val saved = SettingsStore(data).load().settings
        assertEquals(custom, saved.quickSelector)
        store.saveSettings(saved.copy(quickSelector = custom.withBackground(SelectorBackground.Olive)))
        val restored = SettingsStore(data).load().settings.quickSelector
        assertEquals(SelectorStyle.Bookmark, restored.style)
        assertEquals(SelectorBackground.Olive, restored.background)
        assertEquals(SelectorBackground.Dunes, restored.copy(style = SelectorStyle.Dusk).background)
        assertEquals(SelectorBackground.Olive, restored.copy(style = SelectorStyle.Horizon).background)
    }

    @Test
    fun feedbackWaitsForThreeDaysAndAnIdleHomeAndIsNeverRepeated() = runBlocking {
        val data = newDataStore()
        val store = SettingsStore(data)
        assertEquals(false, store.feedback.claim(100, onHome = false))
        assertEquals(false, store.feedback.claim(102, onHome = true))
        assertEquals(false, store.feedback.claim(103, onHome = false))
        assertEquals(true, store.feedback.claim(103, onHome = true))
        assertEquals(false, SettingsStore(data).feedback.claim(110, onHome = true))
    }

    @Test
    fun aFirstLaunchGivesTheDefaultsAndNoPosition() = runBlocking {
        val saved = SettingsStore(newDataStore()).load()
        assertEquals(ReadingSettings(), saved.settings)
        assertNull(saved.lastPosition)
    }

    @Test
    fun theWelcomeIsNotSeenUntilItIsSavedAndStaysSeen() = runBlocking {
        val dataStore = newDataStore()
        assertEquals(false, SettingsStore(dataStore).load().welcomed)
        SettingsStore(dataStore).saveWelcomed()
        assertEquals(true, SettingsStore(dataStore).load().welcomed)
    }

    @Test
    fun eachReaderBackgroundAndItsMotionChoiceSurviveAReopen() = runBlocking {
        val data = newDataStore()
        for (picture in ReaderBackground.entries) for (moving in listOf(false, true)) {
            val settings = ReadingSettings(background = picture, animateBackground = moving)
            SettingsStore(data).saveSettings(settings)
            val read = SettingsStore(data).load().settings
            assertEquals(picture, read.background)
            assertEquals(moving, read.animateBackground)
        }
    }

    @Test
    fun welcomeArtSurvivesReopeningWithoutChangingTheWelcomeFlag() = runBlocking {
        val data = newDataStore()
        val key = stringPreferencesKey("welcome_scene")
        val store = SettingsStore(data)
        store.saveWelcomed()
        for (scene in WelcomeScene.entries) {
            store.saveSettings(ReadingSettings(welcomeScene = scene))
            val saved = SettingsStore(data).load()
            assertEquals(scene, saved.settings.welcomeScene)
            assertEquals(true, saved.welcomed)
        }
        data.edit { it.remove(key) }
        assertEquals(WelcomeScene.Water, store.load().settings.welcomeScene)
        data.edit { it[key] = "UnknownArt" }
        assertFailsWith<IllegalArgumentException> { store.load() }
        Unit
    }

    @Test
    fun savedSettingsAndPositionComeBackUnchanged() = runBlocking {
        val store = SettingsStore(newDataStore())
        val chosen = ReadingSettings(
            layout = ReaderLayout.SideBySide,
            arabicFont = ArabicFont.UthmanicHafs,
            interfaceFont = LatinFont.Figtree,
            translationFont = LatinFont.Literata,
            arabicSize = 40f,
            translationSize = 20f,
            theme = AppTheme.Black,
            followSystem = true,
            lightTheme = AppTheme.Olive,
            darkTheme = AppTheme.Night,
            translationId = "de.aburida",
            background = ReaderBackground.OliveGrove,
            animateBackground = false,
            reciterId = Reciters.Husary.id,
            afterSurah = AfterSurah.Repeat,
            repeatEach = RepeatTimes.FiveTimes,
            repeatRange = RepeatTimes.ThreeTimes,
            speed = PlaybackSpeed.Brisk,
            marks = setOf(ReaderMark.Manzil, ReaderMark.Page),
            digits = NumberDigits.Western,
            lineSpacing = LineSpacing.Roomy,
            keepScreenOn = true,
            autoScroll = AutoScrollSpeed.Medium,
            focusMode = true,
            touchFeedback = false,
            celebration = true,
        )
        store.saveSettings(chosen)
        store.savePosition(AyahRef(18, 10))

        val saved = store.load()
        assertEquals(chosen, saved.settings)
        assertEquals(AyahRef(18, 10), saved.lastPosition)
    }

    @Test
    fun aFileStillOnTheDefaultBeforeInkTakesInkOnceAndALightPickedAfterwardsStays() {
        val dataStore = newDataStore()
        runBlocking {
            dataStore.edit {
                it[stringPreferencesKey("layout")] = "SideBySide"
                it[stringPreferencesKey("arabic_font")] = "UthmanicHafs"
                it[floatPreferencesKey("arabic_size")] = 36f
                it[floatPreferencesKey("translation_size")] = 18f
                it[stringPreferencesKey("theme")] = "Light"
                it[stringPreferencesKey("translation_id")] = "en.sahih"
            }
        }
        val store = SettingsStore(dataStore)
        val moved = runBlocking { store.load() }.settings
        assertEquals(AppTheme.Ink, moved.lightTheme)
        assertEquals(AppTheme.InkNight, moved.darkTheme)
        assertEquals(true, moved.followSystem)

        val light = moved.copy(followSystem = false, theme = AppTheme.Light, lightTheme = AppTheme.Light, darkTheme = AppTheme.Dark)
        runBlocking { store.saveSettings(light) }
        assertEquals(light, runBlocking { store.load() }.settings)
    }

    @Test
    fun aStopSavedAsTheOldDefaultGoesOnOnceAndAStopPickedAfterwardsStays() {
        val dataStore = newDataStore()
        val store = SettingsStore(dataStore)
        runBlocking {
            store.saveSettings(ReadingSettings(afterSurah = AfterSurah.Stop))
            // As an app before 2026-12-22 left it: Stop on file and no mark.
            dataStore.edit { it.remove(booleanPreferencesKey("going_on_is_default")) }
        }
        val moved = runBlocking { store.load() }.settings
        assertEquals(AfterSurah.Continue, moved.afterSurah)

        runBlocking { store.saveSettings(moved.copy(afterSurah = AfterSurah.Stop)) }
        assertEquals(AfterSurah.Stop, runBlocking { store.load() }.settings.afterSurah)
    }

    @Test
    fun aFileSavedBeforeBackgroundsExistedGivesTheDefaultBackground() {
        val dataStore = newDataStore()
        // The six settings of the first version of the file, and nothing about backgrounds.
        runBlocking {
            dataStore.edit {
                it[stringPreferencesKey("layout")] = "SideBySide"
                it[stringPreferencesKey("arabic_font")] = "UthmanicHafs"
                it[floatPreferencesKey("arabic_size")] = 36f
                it[floatPreferencesKey("translation_size")] = 18f
                it[stringPreferencesKey("theme")] = "Night"
                it[stringPreferencesKey("translation_id")] = "en.sahih"
            }
        }
        val loaded = runBlocking { SettingsStore(dataStore).load() }.settings
        assertEquals(ReaderLayout.SideBySide, loaded.layout)
        assertEquals(AppTheme.Night, loaded.theme)
        assertEquals(ReadingSettings().background, loaded.background)
        assertEquals(ReadingSettings().animateBackground, loaded.animateBackground)
        // Nor does it know about following the system: the reader keeps the one theme they chose.
        assertEquals(false, loaded.followSystem)
        assertEquals(AppTheme.Light, loaded.lightTheme)
        assertEquals(AppTheme.Dark, loaded.darkTheme)
        // And not about audio either: the default voice is chosen.
        assertEquals(ReadingSettings().reciterId, loaded.reciterId)
        // Nor about how the player plays.
        assertEquals(AfterSurah.Continue, loaded.afterSurah)
        assertEquals(RepeatTimes.Once, loaded.repeatEach)
        assertEquals(RepeatTimes.Once, loaded.repeatRange)
        assertEquals(PlaybackSpeed.Normal, loaded.speed)
        // Nor about the marks and the digits.
        assertEquals(setOf(ReaderMark.Sajdah, ReaderMark.Juz), loaded.marks)
        assertEquals(NumberDigits.ArabicIndic, loaded.digits)
        assertEquals(LineSpacing.Normal, loaded.lineSpacing)
        // Nor about the reading aids.
        assertEquals(false, loaded.keepScreenOn)
        assertEquals(AutoScrollSpeed.Off, loaded.autoScroll)
        // On, since the capsules of the reader step away while reading (owner, 2026-12-11).
        assertEquals(true, loaded.focusMode)
        // The light vibration is on, as it is on a phone's own keys.
        assertEquals(true, loaded.touchFeedback)
        // The celebration is off.
        assertEquals(false, loaded.celebration)
        // The interface is in the face the app is drawn in, and a translation stays in the system font, as it always was.
        assertEquals(LatinFont.Figtree, loaded.interfaceFont)
        assertEquals(LatinFont.System, loaded.translationFont)
        // Nor about several translations: one is shown.
        assertEquals(emptyList(), loaded.extraTranslationIds)
    }

    @Test
    fun translationsShownUnderTheChosenOneComeBackInOrder() = runBlocking {
        val store = SettingsStore(newDataStore())
        store.saveSettings(ReadingSettings(translationId = "en.sahih", extraTranslationIds = listOf("ur.jalandhry", "de.aburida")))
        assertEquals(listOf("ur.jalandhry", "de.aburida"), store.load().settings.extraTranslationIds)
        // Saving one translation again replaces the list, an empty list is the usual state.
        store.saveSettings(ReadingSettings(translationId = "en.sahih"))
        assertEquals(emptyList(), store.load().settings.extraTranslationIds)
    }

    @Test
    fun aMoreTranslationSavedTwiceStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking {
            SettingsStore(dataStore).saveSettings(ReadingSettings(translationId = "en.sahih"))
            dataStore.edit { it[stringPreferencesKey("extra_translation_ids")] = "en.sahih" }
        }
        assertFailsWith<IllegalArgumentException> { runBlocking { SettingsStore(dataStore).load() } }
    }

    @Test
    fun choosingNoMarksAtAllIsSavedAndIsNotTheDefault() = runBlocking {
        val store = SettingsStore(newDataStore())
        store.saveSettings(ReadingSettings(marks = emptySet()))

        assertEquals(emptySet(), store.load().settings.marks)
    }

    @Test
    fun aReciterThatIsNotInTheBuildStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking {
            SettingsStore(dataStore).saveSettings(ReadingSettings())
            dataStore.edit { it[stringPreferencesKey("reciter")] = "ar.nobody" }
        }
        assertFailsWith<IllegalArgumentException> { runBlocking { SettingsStore(dataStore).load() } }
    }

    @Test
    fun aPlayerChoiceThatNoLongerExistsStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking {
            SettingsStore(dataStore).saveSettings(ReadingSettings())
            dataStore.edit { it[stringPreferencesKey("speed")] = "Warp" }
        }
        assertFailsWith<IllegalArgumentException> { runBlocking { SettingsStore(dataStore).load() } }
    }

    @Test
    fun aDarkThemeSavedForLightModeStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking {
            SettingsStore(dataStore).saveSettings(ReadingSettings())
            dataStore.edit { it[stringPreferencesKey("light_theme")] = "Black" }
        }
        assertFailsWith<IllegalArgumentException> { runBlocking { SettingsStore(dataStore).load() } }
    }

    @Test
    fun aBackgroundNameThatDoesNotExistStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking {
            SettingsStore(dataStore).saveSettings(ReadingSettings())
            dataStore.edit { it[stringPreferencesKey("background")] = "Desert" }
        }
        assertFailsWith<IllegalArgumentException> { runBlocking { SettingsStore(dataStore).load() } }
    }

    @Test
    fun savedPlacesThatOlderVersionsKeptHereAreReadAndCanBeTakenOut() = runBlocking {
        val dataStore = newDataStore()
        val store = SettingsStore(dataStore)
        assertEquals(emptySet(), store.load().legacyFavorites)
        // What the first version wrote: one "surah:ayah" word per ayah. A later one wrote runs, "surah:first-last", next to them.
        dataStore.edit { it[stringSetPreferencesKey("favorites")] = setOf("2:34", "18:10", "2:5-9") }
        assertEquals(setOf(SavedPassage(AyahRef(2, 34)), SavedPassage(AyahRef(18, 10)), SavedPassage(AyahRef(2, 5), AyahRef(2, 9))), store.load().legacyFavorites)

        store.clearLegacyFavorites()
        assertEquals(emptySet(), store.load().legacyFavorites)
    }

    @Test
    fun aSavedRunThatRunsBackwardsStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking { dataStore.edit { it[stringSetPreferencesKey("favorites")] = setOf("2:9-5") } }
        assertFailsWith<IllegalArgumentException> { runBlocking { SettingsStore(dataStore).load() } }
    }

    @Test
    fun recentPlacesComeBackNewestFirstAndSavingReplacesThem() = runBlocking {
        val store = SettingsStore(newDataStore())
        assertEquals(emptyList(), store.load().recentPlaces)
        store.saveRecentPlaces(listOf(AyahRef(2, 34), AyahRef(18, 10)))
        assertEquals(listOf(AyahRef(2, 34), AyahRef(18, 10)), store.load().recentPlaces)
        store.saveRecentPlaces(emptyList())
        assertEquals(emptyList(), store.load().recentPlaces)
    }

    @Test
    fun aRecentPlaceThatIsNotWrittenAsSurahAndAyahStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking { dataStore.edit { it[stringPreferencesKey("recent_places")] = "2:34\nnonsense" } }
        assertFailsWith<IllegalStateException> { runBlocking { SettingsStore(dataStore).load() } }
    }

    @Test
    fun recentSearchesComeBackNewestFirstAndSavingReplacesThem() = runBlocking {
        val store = SettingsStore(newDataStore())
        assertEquals(emptyList(), store.load().recentSearches)
        store.saveRecentSearches(listOf("baqara 34", "2:255", "mercy"))
        assertEquals(listOf("baqara 34", "2:255", "mercy"), store.load().recentSearches)
        store.saveRecentSearches(emptyList())
        assertEquals(emptyList(), store.load().recentSearches)
    }

    @Test
    fun aSavedAyahThatIsNotWrittenAsSurahAndAyahStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking { dataStore.edit { it[stringSetPreferencesKey("favorites")] = setOf("2-34") } }
        assertFailsWith<IllegalStateException> { runBlocking { SettingsStore(dataStore).load() } }
    }

    @Test
    fun noTranslationIsAChoiceThatIsSavedToo() = runBlocking {
        val store = SettingsStore(newDataStore())
        store.saveSettings(ReadingSettings(translationId = null))
        assertNull(store.load().settings.translationId)
    }

    @Test
    fun onlySomeSettingsSavedIsBrokenDataAndStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking { dataStore.edit { it[stringPreferencesKey("layout")] = "Stacked" } }
        assertFailsWith<IllegalStateException> { runBlocking { SettingsStore(dataStore).load() } }
    }

    @Test
    fun aNameThatNoLongerExistsStopsTheLoad() {
        val dataStore = newDataStore()
        runBlocking {
            SettingsStore(dataStore).saveSettings(ReadingSettings())
            dataStore.edit { it[stringPreferencesKey("theme")] = "Purple" }
        }
        assertFailsWith<IllegalArgumentException> { runBlocking { SettingsStore(dataStore).load() } }
    }
}
