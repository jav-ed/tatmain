package com.example.quran.navigation

import androidx.navigation3.runtime.NavKey
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.feature.settings.SettingsTopic
import kotlinx.serialization.Serializable
import com.example.quran.core.model.translation.FoundText

/**
 * The places the reader can be, kept on the navigation back stack. Each is serializable so the stack
 * survives a rotation or a restart on every platform. A jump from anywhere (a search result, a dua, a
 * favorite) is just a Reader route pushed on the stack, which also gives the way back.
 */
@Serializable
sealed interface Route : NavKey

/** The page of all features (the old main menu, the home's corner button and the slide down open it): the Quran's block and one line for every feature (Project_Manag/Docs/Design/Navigation/linker_Navigation.md). It is on top of the home, so Back returns there. */
@Serializable
data object MainMenu : Route

/**
 * The home you slide from: a quiet picture with the day and the next prayer, and what the reader chose a slide away (Project_Manag/Docs/Design/Home/linker_Home.md). It is the first
 * page of the app and the bottom of every back stack, so Back always ends there; the page of all features ([MainMenu]) is put on top of it.
 */
@Serializable
data object HomePage : Route

/** The choices behind the home: the starting picture, what each slide brings and the two quiet extras (Project_Manag/Docs/Design/Home/brainstorm_Directions_And_Scenes.md). */
@Serializable
data object HomeSettingsPage : Route

/** The starting picture of the home, chosen from small pictures. */
@Serializable
data class HomePicturePage(val startOnScene: Boolean = false) : Route

/** What one direction of the finger brings on the home. */
@Serializable
data class HomeSlidePage(val direction: FingerDirection) : Route

/** The All surahs page: the list of surahs, the other ways to browse, the quick jump and the search. */
@Serializable
data object SurahList : Route

/** The settings page, opened by the gear of the main menu: every choice of the reader in groups, each row naming what is chosen now, then what is on the phone and what the app is made of. */
@Serializable
data object SettingsPage : Route

/** One topic of the settings (reciter, theme, text size and so on) on a page of its own. */
@Serializable
data class SettingsTopicPage(val topic: SettingsTopic) : Route

/** The reading settings on a page of their own. */
@Serializable
data object ReadingSettingsPage : Route

/** The full page opened from Aa, with the reader or dua kept underneath. */
@Serializable
data object ReadingAppearance : Route

/** The proof page (feature SD8): the text files of the app against the fingerprints recorded at the build. */
@Serializable
data object TextCheckPage : Route

/** The first-run page (feature SD5): a welcome, the translation and the reciter to choose, and a way to start reading at once. */
@Serializable
data object Welcome : Route

/** Replay the welcome artwork without reopening first-run setup. */
@Serializable
data object SignaturePage : Route

/** The ayat the reader saved. */
@Serializable
data object SavedAyahs : Route

/** The reader's notes, with a search over them (feature P4). */
@Serializable
data object NotesPage : Route

/** The collections the reader made (feature P2). */
@Serializable
data object CollectionsPage : Route

/** One collection, by its id, with the places in it. */
@Serializable
data class CollectionPage(val id: String) : Route

/** The reading goal (feature P6). */
@Serializable
data object ReadingGoalPage : Route

/** Backing up the reader's own data as text, and restoring it (feature P10). */
@Serializable
data object BackupPage : Route

/** What the reader can download and what is on the phone, by kind (Project_Manag/Docs/Decisions/downloads.md). */
@Serializable
data object DownloadsPage : Route

/** The reciters: a face, a short hearing and the state of the recitation for each, the way to choose a voice and to get its recitation. */
@Serializable
data object RecitersPage : Route

/** One reciter: what the recording is, a hearing of the voice, the choice of it and the recitation surah by surah. */
@Serializable
data class ReciterPage(val reciterId: String) : Route

/** Exact juz recordings of one reciter, sharing files with the surah downloads. */
@Serializable
data class ReciterJuzPage(val reciterId: String) : Route

/** The languages a translation is read aloud in, each with what of it is on the phone. */
@Serializable
data object SpokenLanguagesPage : Route

/** The language of the app's own words. */
@Serializable
data object LanguagePage : Route

/** One translation that is read aloud, to keep on the phone by surah or by juz. */
@Serializable
data class SpokenVoicePage(val voiceId: String) : Route

@Serializable
data class ReciterPortraitsPage(val reciterId: String) : Route

/**
 * One kind of the credits (the recitations, the fonts ...) by its id in the credit tree. Every level of the tree is a route with ids only, in the regular serializable back stack, so system Back,
 * a turn of the phone and a killed app keep the place (Project_Manag/Docs/Thanks/credits_Tree.md).
 */
@Serializable
data class CreditCategoryPage(val categoryId: String) : Route

/** The credits of one reciter: the voice and the photographs. */
@Serializable
data class CreditReciterPage(val reciterId: String) : Route

/** The credit of one original photograph, available even before its optional image is downloaded. */
@Serializable
data class PhotoCreditPage(val reciterId: String, val file: String) : Route

/** The packs of one kind, to get or to remove. */
@Serializable
data class DownloadKindPage(val kind: AssetKind) : Route

/** One of those who made a whole work available (Tanzil, MP3Quran.net ...), by the id of the credit provider: what they gave. */
@Serializable
data class CreditGiverPage(val giverId: String) : Route

/** Every source by kind, with the licences. */
@Serializable
data object CreditSourcesPage : Route

/** The thanks page: the people who made the work available, and the way to every source. */
@Serializable
data object Credits : Route

/** The mistakes we know of in the translations, and why such a text is still offered. */
@Serializable
data object KnownMistakesPage : Route

/** What the app keeps and what leaves the phone. */
@Serializable
data object Privacy : Route

/** Early-version notes and the way to send feedback. */
@Serializable
data object AppNews : Route

/** How to reach us: three reasons that open the reader's own email app with a draft, and the address to copy. */
@Serializable
data object Contact : Route

/** Contact us, opened from a check of the text that failed: [found] goes into the letter. */
@Serializable
data class ContactAboutCheck(val found: String) : Route

/** The prayer times: the times of the day for the reader's place, the prayer that comes next (Project_Manag/Docs/Azan/screens.md). */
@Serializable
data object PrayerTimesPage : Route

@Serializable
data object QiblaPage : Route

/** The choices behind the prayer times: place, method, Asr, the rule for far north places, minutes added, the clock. */
@Serializable
data object PrayerSettingsPage : Route

/** The place of the prayer times: a search over the short city list, or typed coordinates and a time zone. */
@Serializable
data object PrayerPlacePage : Route

/** The methods of calculating the prayer times, with the numbers and an explanation of each. */
@Serializable
data object PrayerMethodPage : Route

/** The month of prayer times: every day of a month as a row of the six times (Project_Manag/Docs/Azan/screens.md). */
@Serializable
data object PrayerMonthPage : Route

/** The call to prayer: which prayers the phone makes a notice for, the reminder before them, and what the phone still has to allow (Project_Manag/Docs/Azan/screens.md). */
@Serializable
data object PrayerCallPage : Route

/** The screen of the call to prayer of [prayer] (its name as in [com.example.quran.core.prayer.model.Prayer]) while the adhan sounds: the scene of the hour, the phrase being called and Stop (Project_Manag/Docs/Azan/screens.md). */
@Serializable
data class AdhanPage(val prayer: String) : Route

/** Displayed only while the test service is playing. Never persist this in the navigation stack. */
@Serializable
internal data object AdhanTestPage : Route

/** The adhan's own settings page: the adhan screen at full size with the choices of its picture, effects, words and sound floating over it (Project_Manag/Docs/Azan/screens.md). */
@Serializable
data object AdhanLookPage : Route

/** The calendar: the month as a grid with the Hijri and the Gregorian days, the day that is selected and the days that matter that are coming (Project_Manag/Docs/Calendar/screens.md). */
@Serializable
data object CalendarPage : Route

/** The days that matter of one Hijri year, in the order they fall. */
@Serializable
data object SpecialDaysPage : Route

/** The converter: a date of the Gregorian calendar in the Hijri one and back (Project_Manag/Docs/Calendar/screens.md). */
@Serializable
data object ConvertPage : Route

/** The choices behind the dates: the way of counting, the adjustment in days and the first day of the week. */
@Serializable
data object CalendarSettingsPage : Route

/** Explicitly selected, approximate notices before dates in the existing calendar catalogue. */
@Serializable
data object CalendarNoticesPage : Route

/** The reader, opened at a surah and an ayah. A link to a range ([lastAyah] after [ayah]) marks the whole range until something is recited. [found] is what a search found there. [visit] tells two openings of the same place apart, see ReaderVisits.kt. */
@Serializable
data class Reader(val surah: Int, val ayah: Int, val lastAyah: Int = ayah, val visit: Int = 0, val found: FoundText? = null) : Route

/** What is known about one surah at a glance: place, order, length, juz, pages and prostrations. */
@Serializable
data class SurahFactsPage(val surah: Int) : Route

/** The duas section (Project_Manag/Docs/Dua/plan.md): its categories. The page and the two below it exist only in a build that holds a duas file. */
@Serializable
data object DuaPage : Route

/** The duas of one category, by the id the duas file gives it. */
@Serializable
data class DuaCategoryPage(val id: String) : Route

/** One dua, by the id the duas file gives it. */
@Serializable
data class DuaDetailPage(val id: String) : Route
