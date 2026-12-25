package com.example.quran.feature.settings

import com.example.quran.feature.settings.about.credits.CREDITS_TITLE
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.AppIcon
import com.example.quran.core.translations.mistakes.KNOWN_MISTAKES_TITLE
import com.example.quran.core.settings.ReadingSettings

internal enum class RowKind { Home, Link, Play, AllReading }

internal class SettingsGroup(val title: String?, val rows: List<SettingsItem>)

internal class SettingsItem(
    val title: String,
    val summary: String,
    val icon: ImageVector?,
    val open: (() -> Unit)?,
    val keywords: String = "",
    val topic: SettingsTopic? = null,
    val kind: RowKind = RowKind.Link,
    val appIcon: AppIcon? = null,
) {
    init {
        require((kind == RowKind.Play) == (open == null)) { "Only the playback switch has no destination, got $title ($kind)" }
    }

    // Match the visible value too. A reader may remember their reciter's name or city better than the name of the setting.
    fun matches(terms: List<String>): Boolean {
        if (terms.isEmpty()) return true
        val words = listOf(title, summary, keywords).joinToString(" ").lowercase()
        return terms.all { it in words }
    }
}

/** Keep search vocabulary with the destination. A missing platform capability leaves no dead link in search. */
internal fun settingsIndex(
    settings: ReadingSettings,
    translations: List<TranslationChoice>,
    home: String,
    prayer: String,
    calendar: String,
    call: String?,
    links: SettingsLinks,
    appIcon: AppIcon?,
    onOpenIcon: () -> Unit,
): List<SettingsGroup> {
    fun topic(topic: SettingsTopic, icon: ImageVector, words: String) =
        SettingsItem(topic.title, topic.summary(settings, translations), icon, { links.openTopic(topic) }, words, topic)

    return listOf(
        SettingsGroup(null, listOf(
            SettingsItem("Home", home, null, links.openHome, "picture landscape gestures swipe slides wallpaper", kind = RowKind.Home),
        )),
        SettingsGroup("Prayer and calendar", buildList {
            add(SettingsItem("Prayer times", prayer, LucideIcons.SunMoon, links.openPrayer, "location city place method calculation asr madhab clock imsak minutes adjustments latitude"))
            links.openCall?.let { open ->
                add(SettingsItem("Call to prayer", checkNotNull(call) { "Prayer call settings need the current call summary" }, LucideIcons.Bell, open, "adhan azan athan voice reminder alarm sound notifications"))
            }
            add(SettingsItem("Calendar", calendar, LucideIcons.CalendarDays, links.openCalendar, "dates hijri gregorian"))
        }),
        SettingsGroup("Reading", listOf(
            topic(SettingsTopic.Translation, LucideIcons.Languages, "languages translators transliteration Arabic only"),
            topic(SettingsTopic.View, LucideIcons.Columns2, "view spacing lines"),
            topic(SettingsTopic.Marks, LucideIcons.Bookmark, "juz prostration sajdah"),
            topic(SettingsTopic.ReadingAids, LucideIcons.BookOpenText, "keep screen on focus auto scroll speed"),
            SettingsItem("All reading settings", "", null, links.openAllReading, "how you read", kind = RowKind.AllReading),
        )),
        SettingsGroup("Appearance", listOfNotNull(
            links.openWidgets?.let { SettingsItem("Widgets", "Home screen widgets and prayer notifications", LucideIcons.Columns2, it, "gallery background layout launcher prayer times timetable notification countdown reading date") },
            topic(SettingsTopic.Theme, LucideIcons.Palette, "appearance light dark colours colors night"),
            appIcon?.let {
                SettingsItem("App icon", it.label, null, onOpenIcon, "appearance launcher logo water drop classic green star", appIcon = it)
            },
            topic(SettingsTopic.Background, LucideIcons.Image, "appearance reader paper texture"),
            topic(SettingsTopic.TextSize, LucideIcons.ALargeSmall, "appearance font size arabic translation"),
            topic(SettingsTopic.Fonts, LucideIcons.Type, "appearance typeface script arabic translation"),
        )),
        SettingsGroup("Sound and touch", listOf(
            topic(SettingsTopic.Reciter, LucideIcons.AudioLines, "recitation voice audio playback"),
            topic(SettingsTopic.Selector, LucideIcons.ArrowLeftRight, "audio player swipe slide cancel seek ruler horizon bookmark dusk background olive dunes coast mosque glass"),
            SettingsItem("Play button on surah rows", "When this is off, hold a surah to play it.", null, null, "listen playback audio", kind = RowKind.Play),
            topic(SettingsTopic.Feedback, LucideIcons.Vibrate, "haptics vibration celebration"),
        )),
        SettingsGroup("On this phone", buildList {
            links.openDownloads?.let { add(SettingsItem("Downloads", if (links.updatesWait) "A newer version waits for you" else "Translations and recitations on this phone", LucideIcons.Download, it, "storage offline audio")) }
            add(SettingsItem("Back up and restore", "Saved items, reading progress and settings", LucideIcons.Archive, links.openBackup, "backup export import password restore file"))
        }),
        SettingsGroup("About", listOf(
            SettingsItem("The name Tatmain", "Replay welcome · ${settings.welcomeScene.label}", LucideIcons.PlayFilled, links.openSignature,
                "animation meaning introduction " + WelcomeScene.entries.joinToString(" ") { it.label }),
            SettingsItem(CREDITS_TITLE, "The people behind the work, and every source", LucideIcons.ScrollText, links.openCredits, "sources credits licences licenses"),
            SettingsItem("Check Arabic (Quran)", "Checks that every surah and ayah is there and in its place. It does not compare the letters.", LucideIcons.FileCheck, links.openTextCheck, "verify text"),
            SettingsItem(KNOWN_MISTAKES_TITLE, "In the translations, and why these are still here", LucideIcons.CircleAlert, links.openMistakes, "wrong error translation correction missing"),
            SettingsItem("Privacy", "What stays on your phone and what leaves it", LucideIcons.ShieldCheck, links.openPrivacy, "data"),
            SettingsItem("Contact us", "Questions, mistakes and anything about a source", LucideIcons.Mail, links.openContact, "email help"),
        )),
    )
}
