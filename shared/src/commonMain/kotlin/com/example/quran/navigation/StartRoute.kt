package com.example.quran.navigation

import com.example.quran.core.audio.Reciters
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.design.gestures.FingerDirection
import com.example.quran.feature.settings.SettingsTopic
import com.example.quran.core.audio.spoken.TranslationVoices

/**
 * Turns a start-screen text into the back stack the app opens with. It began as a development aid: it lets
 * a script open the reader straight away (a desktop argument, an Android intent extra) because
 * synthetic clicks do not reach a Compose window. Real navigation never goes through it, except one tap:
 * a cold-start prayer/calendar notice opens its route this way. Live notification taps use NoticeNavigation instead.
 * Every stack has the home at the bottom, as the app's own stacks have, so Back always ends there; the page of all features (the old main menu) comes next on most of them.
 *
 *   home            the home you slide from, alone on the stack
 *   menu            the page of all features, over the home
 *   list            the All surahs page (the list of surahs), over the main menu
 *   reader:2:34     the reader at surah 2, ayah 34, with the All surahs page underneath so Back works
 *   reader:2:34-40  the same, with ayat 34 to 40 marked as a link to a range does
 *   facts:2         the facts of surah 2, with the All surahs page underneath
 *   news            app news and feedback
 *   welcome         the first-run page, over the main menu
 *   saved | notes | collections | goal   those pages, over the main menu
 *   prayer | prayer:settings | prayer:place | prayer:method | prayer:call   the prayer times and the pages of their choices and of the call to prayer, over the main menu (each page under the next: settings under place and method)
 *   adhan:<prayer>  the screen of the call to prayer of that prayer (fajr, dhuhr, asr, maghrib, isha), over the prayer times
 *   adhan:look      the adhan's own settings page with the screen live, over the page of the call
 *   calendar | calendar:days | calendar:settings | calendar:convert | calendar:notices   the calendar, the days that matter of a year, the choices behind the dates, the converter and the choices behind the dates, over the main menu (the days and the choices over the calendar)
 *   duas | duas:<category> | duas:<category>:<dua>   the duas section, a category of it, one dua of it (ids as the duas file gives them), over the main menu; the build must hold a duas file
 *   settings:topics   the settings page with every choice in groups, over the main menu
 *   settings:home | settings:home:picture | settings:home:up (right, left, down)   the settings of the home, its starting picture, the choice of one slide, over the settings page
 *   settings          the page that holds all the reading choices, over the settings page
 *   textcheck | credits | privacy | mistakes | contact | backup | downloads | reciters   those pages, over the settings page, where the reader finds them
 *   credits:sources | credits:giver:<provider id>   every source by kind, what one giver gave (credits:giver:download:Tanzil), over the thanks page
 *   credits:<kind> | credits:reciter:<id> | credits:photo:<id>:<file>   one kind of the credits (text, recitations, readings, photographs, adhan, fonts, prayer, software), the credits of one reciter, the credit of one photograph, each over the page above it in the credit tree
 *   downloads:translations   the list of one kind of download, with the downloads page underneath (the kinds are the labels of AssetKind in lower case)
 *   reciter:<id>     the page of one reciter by its id (for example reciter:ar.husary), with the reciters underneath
 *   reciter:<id>:juz the juz downloads of that voice, over its reciter page
 *
 * Anything else is an error on purpose: a typo in a script must be seen, not turned into the main menu.
 */
fun parseStartRoute(text: String): List<Route> = if (text == "home") listOf(HomePage) else listOf(HomePage) + parseAboveHome(text)

// The pages of the credit tree, each over the one above it: a reciter is reached through the recitations, a photograph through the photographs and its reciter. A kind that does not
// exist is an error on the page itself, where the tree knows the kinds (this parser has no data).
private fun creditsStack(text: String, parts: List<String>): List<Route> {
    val hub = listOf(MainMenu, SettingsPage, Credits)
    // The id of a provider has a colon of its own (download:Tanzil), so everything after "giver" is the id.
    if (parts.size >= 3 && parts[1] == "giver") return hub + CreditGiverPage(parts.drop(2).joinToString(":"))
    val kinds = hub + CreditSourcesPage
    return when {
        parts.size == 2 && parts[1] == "sources" -> kinds
        parts.size == 2 && parts[1] != "reciter" && parts[1] != "photo" && parts[1] != "giver" -> kinds + CreditCategoryPage(parts[1])
        parts.size == 3 && parts[1] == "reciter" -> kinds + CreditCategoryPage("recitations") + CreditReciterPage(Reciters.byId(parts[2]).id)
        parts.size == 4 && parts[1] == "photo" -> {
            val reciter = Reciters.byId(parts[2])
            kinds + CreditCategoryPage("photographs") + CreditReciterPage(reciter.id) + PhotoCreditPage(reciter.id, parts[3])
        }
        else -> error("A credits route is credits:sources, credits:giver:<id>, credits:<kind>, credits:reciter:<id> or credits:photo:<id>:<file>, this one is not: $text")
    }
}

// The stack of a start text from the page of all features up: the home is under every one of them.
private fun parseAboveHome(text: String): List<Route> {
    if (text == "menu") return listOf(MainMenu)
    if (text == "list") return listOf(MainMenu, SurahList)
    if (text == "welcome") return listOf(MainMenu, Welcome)
    if (text == "saved") return listOf(MainMenu, SavedAyahs)
    if (text == "notes") return listOf(MainMenu, NotesPage)
    if (text == "collections") return listOf(MainMenu, CollectionsPage)
    if (text == "goal") return listOf(MainMenu, ReadingGoalPage)
    if (text == "qibla") return listOf(MainMenu, QiblaPage)
    if (text == "prayer") return listOf(MainMenu, PrayerTimesPage)
    if (text == "prayer:settings") return listOf(MainMenu, PrayerTimesPage, PrayerSettingsPage)
    if (text == "prayer:month") return listOf(MainMenu, PrayerTimesPage, PrayerMonthPage)
    if (text == "prayer:call") return listOf(MainMenu, PrayerTimesPage, PrayerCallPage)
    if (text == "prayer:place") return listOf(MainMenu, PrayerTimesPage, PrayerSettingsPage, PrayerPlacePage)
    if (text == "prayer:method") return listOf(MainMenu, PrayerTimesPage, PrayerSettingsPage, PrayerMethodPage)
    if (text == "calendar") return listOf(MainMenu, CalendarPage)
    if (text == "calendar:days") return listOf(MainMenu, CalendarPage, SpecialDaysPage)
    if (text == "calendar:settings") return listOf(MainMenu, CalendarPage, CalendarSettingsPage)
    if (text == "calendar:notices") return listOf(MainMenu, CalendarPage, CalendarSettingsPage, CalendarNoticesPage)
    if (text == "calendar:convert") return listOf(MainMenu, CalendarPage, ConvertPage)
    if (text == "duas") return listOf(MainMenu, DuaPage)
    if (text == "settings:topics") return listOf(MainMenu, SettingsPage)
    if (text == "settings") return listOf(MainMenu, SettingsPage, ReadingSettingsPage)
    if (text == "settings:language") return listOf(MainMenu, SettingsPage, LanguagePage)
    if (text == "settings:home") return listOf(MainMenu, SettingsPage, HomeSettingsPage)
    if (text == "settings:home:picture") return listOf(MainMenu, SettingsPage, HomeSettingsPage, HomePicturePage())
    if (text == "textcheck") return listOf(MainMenu, SettingsPage, TextCheckPage)
    if (text == "credits") return listOf(MainMenu, SettingsPage, Credits)
    if (text == "news") return listOf(MainMenu, AppNews)
    if (text == "privacy") return listOf(MainMenu, SettingsPage, Privacy)
    if (text == "mistakes") return listOf(MainMenu, SettingsPage, KnownMistakesPage)
    if (text == "contact") return listOf(MainMenu, SettingsPage, Contact)
    if (text == "backup") return listOf(MainMenu, SettingsPage, BackupPage)
    if (text == "downloads") return listOf(MainMenu, SettingsPage, DownloadsPage)
    if (text == "reciters") return listOf(MainMenu, SettingsPage, RecitersPage)

    val parts = text.split(":")
    if (text == "adhan:look") return listOf(MainMenu, PrayerTimesPage, PrayerCallPage, AdhanLookPage)
    if (parts.size == 2 && parts[0] == "adhan") return listOf(MainMenu, PrayerTimesPage, AdhanPage(adhanPrayer(parts[1]).name))
    if (parts.size == 2 && parts[0] == "duas") return listOf(MainMenu, DuaPage, DuaCategoryPage(parts[1]))
    if (parts.size == 3 && parts[0] == "duas") return listOf(MainMenu, DuaPage, DuaCategoryPage(parts[1]), DuaDetailPage(parts[2]))
    if (parts.size == 2 && parts[0] == "settings") {
        SettingsTopic.entries.firstOrNull { it.name.lowercase() == parts[1] }?.let {
            return listOf(MainMenu, SettingsPage, SettingsTopicPage(it))
        }
    }
    if (parts.size == 3 && parts[0] == "settings" && parts[1] == "home") {
        val direction = requireNotNull(FingerDirection.entries.firstOrNull { it.name.lowercase() == parts[2] }) { "Direction in start route '$text' is not one of ${FingerDirection.entries.map { it.name.lowercase() }}" }
        return listOf(MainMenu, SettingsPage, HomeSettingsPage, HomeSlidePage(direction))
    }
    if (parts.size == 3 && parts[0] == "reciter" && parts[2] == "juz") {
        val reciter = Reciters.byId(parts[1])
        return listOf(MainMenu, SettingsPage, RecitersPage, ReciterPage(reciter.id), ReciterJuzPage(reciter.id))
    }
    if (parts.size == 3 && parts[0] == "reciter" && parts[2] == "photos") {
        val reciter = Reciters.byId(parts[1])
        return listOf(MainMenu, SettingsPage, RecitersPage, ReciterPage(reciter.id), ReciterPortraitsPage(reciter.id))
    }
    if (parts[0] == "credits") return creditsStack(text, parts)
    if (parts.size == 2 && parts[0] == "reciter") {
        // The reciter is by its id, which has a dot but no colon. One that does not exist is an error on purpose.
        return listOf(MainMenu, SettingsPage, RecitersPage, ReciterPage(Reciters.byId(parts[1]).id))
    }
    if (parts.size == 2 && parts[0] == "downloads" && parts[1] == AssetKind.Recitation.route) return listOf(MainMenu, SettingsPage, DownloadsPage, RecitersPage)
    if (parts[0] == "downloads" && parts.getOrNull(1) == AssetKind.SpokenTranslation.route) {
        val languages = listOf(MainMenu, SettingsPage, DownloadsPage, SpokenLanguagesPage)
        return if (parts.size == 2) languages else languages + SpokenVoicePage(TranslationVoices.byId(parts[2]).id)
    }
    if (parts.size == 2 && parts[0] == "downloads") {
        val kind = requireNotNull(AssetKind.entries.firstOrNull { it.route == parts[1] }) { "Download kind in start route '$text' is not one of ${AssetKind.entries.map { it.route }}" }
        return listOf(MainMenu, SettingsPage, DownloadsPage, DownloadKindPage(kind))
    }
    if (parts.size == 2 && parts[0] == "facts") {
        val surah = requireNotNull(parts[1].toIntOrNull()) { "Surah in start route '$text' is not a number" }
        return listOf(MainMenu, SurahList, SurahFactsPage(surah))
    }
    require(parts.size == 3 && parts[0] == "reader") { "Start route must be home, menu, list, welcome, news, saved, notes, collections, goal, prayer, prayer:settings, prayer:place, prayer:method, prayer:month, prayer:call, calendar, calendar:days, calendar:settings, calendar:convert, calendar:notices, settings, settings:topics, settings:home, settings:home:picture, settings:home:<direction>, textcheck, credits, privacy, mistakes, contact, backup, downloads, downloads:<kind>, reciters, reciter:<id>, facts:<surah> or reader:<surah>:<ayah>, got '$text'" }
    val surah = requireNotNull(parts[1].toIntOrNull()) { "Surah in start route '$text' is not a number" }
    val ayahs = parts[2].split("-")
    require(ayahs.size in 1..2) { "Ayah in start route '$text' is not a number or a range like 34-40" }
    val ayah = requireNotNull(ayahs[0].toIntOrNull()) { "Ayah in start route '$text' is not a number" }
    val lastAyah = ayahs.getOrNull(1)?.let { requireNotNull(it.toIntOrNull()) { "Last ayah in start route '$text' is not a number" } } ?: ayah
    return listOf(MainMenu, SurahList, Reader(surah, ayah, lastAyah))
}

// The five prayers a call is made for, by their names in lower case; sunrise has no call.
private fun adhanPrayer(name: String): com.example.quran.core.prayer.model.Prayer {
    val prayer = com.example.quran.core.prayer.model.Prayer.entries.firstOrNull { it.name.lowercase() == name }
    require(prayer != null && prayer != com.example.quran.core.prayer.model.Prayer.NONE && prayer != com.example.quran.core.prayer.model.Prayer.SUNRISE) { "adhan:<prayer> takes fajr, dhuhr, asr, maghrib or isha, not '$name'" }
    return prayer
}

/** How a kind of download is named in a start route. A route is typed by us and is the same in every language, so it is not the word of the page. */
private val AssetKind.route: String
    get() = when (this) {
        AssetKind.Translation -> "translations"
        AssetKind.Recitation -> "recitations"
        AssetKind.SpokenTranslation -> "translations read aloud"
        AssetKind.Font -> "fonts"
        AssetKind.Adhan -> "adhan voices"
        AssetKind.Picture -> "photographs"
        AssetKind.Background -> "backgrounds"
        AssetKind.QuranText -> "arabic (quran)"
    }
