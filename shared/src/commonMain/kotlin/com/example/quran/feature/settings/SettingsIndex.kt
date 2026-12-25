package com.example.quran.feature.settings

import com.example.quran.core.language.Words
import com.example.quran.core.language.words.SharedPagesText
import com.example.quran.core.language.words.SettingsTopicsText
import com.example.quran.core.language.words.SettingsIndexText
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.signature.WelcomeScene
import com.example.quran.core.model.translation.TranslationChoice
import com.example.quran.core.settings.AppIcon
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
            SettingsItem(SharedPagesText.home, home, null, links.openHome, SettingsIndexText.searchHome, kind = RowKind.Home),
            // At the top, so a reader who meets the app in a language they do not read finds it by its picture.
            SettingsItem(SharedPagesText.language, Words.language.ownName, LucideIcons.Globe, links.openLanguage, SettingsIndexText.searchLanguage),
        )),
        SettingsGroup(SettingsIndexText.prayerAndCalendar, buildList {
            add(SettingsItem(SharedPagesText.prayerTimes, prayer, LucideIcons.SunMoon, links.openPrayer, SettingsIndexText.searchPrayer))
            links.openCall?.let { open ->
                add(SettingsItem(SharedPagesText.callToPrayer, checkNotNull(call) { "Prayer call settings need the current call summary" }, LucideIcons.Bell, open, SettingsIndexText.searchCall))
            }
            add(SettingsItem(SharedPagesText.calendar, calendar, LucideIcons.CalendarDays, links.openCalendar, SettingsIndexText.searchCalendar))
        }),
        SettingsGroup(SettingsIndexText.reading, listOf(
            topic(SettingsTopic.Translation, LucideIcons.Languages, SettingsTopicsText.searchTranslation),
            topic(SettingsTopic.View, LucideIcons.Columns2, SettingsTopicsText.searchView),
            topic(SettingsTopic.Marks, LucideIcons.Bookmark, SettingsTopicsText.searchMarks),
            topic(SettingsTopic.ReadingAids, LucideIcons.BookOpenText, SettingsTopicsText.searchAids),
            SettingsItem(SettingsIndexText.allReading, "", null, links.openAllReading, SettingsIndexText.searchAllReading, kind = RowKind.AllReading),
        )),
        SettingsGroup(SettingsIndexText.appearance, listOfNotNull(
            links.openWidgets?.let { SettingsItem(SettingsIndexText.widgets, SettingsIndexText.widgetsLine, LucideIcons.Columns2, it, SettingsIndexText.searchWidgets) },
            topic(SettingsTopic.Theme, LucideIcons.Palette, SettingsTopicsText.searchTheme),
            appIcon?.let {
                SettingsItem(SettingsIndexText.appIcon, it.label, null, onOpenIcon, SettingsIndexText.searchAppIcon, appIcon = it)
            },
            topic(SettingsTopic.Background, LucideIcons.Image, SettingsTopicsText.searchBackground),
            topic(SettingsTopic.TextSize, LucideIcons.ALargeSmall, SettingsTopicsText.searchTextSize),
            topic(SettingsTopic.Fonts, LucideIcons.Type, SettingsTopicsText.searchFonts),
        )),
        SettingsGroup(SettingsIndexText.soundAndTouch, listOf(
            topic(SettingsTopic.Reciter, LucideIcons.AudioLines, SettingsTopicsText.searchReciter),
            topic(SettingsTopic.Selector, LucideIcons.ArrowLeftRight, SettingsTopicsText.searchSelector),
            SettingsItem(SettingsIndexText.playOnRows, SettingsIndexText.playOnRowsLine, null, null, SettingsIndexText.searchPlayOnRows, kind = RowKind.Play),
            topic(SettingsTopic.Feedback, LucideIcons.Vibrate, SettingsTopicsText.searchFeedback),
        )),
        SettingsGroup(SettingsIndexText.onThisPhone, buildList {
            links.openDownloads?.let { add(SettingsItem(SettingsIndexText.downloads, if (links.updatesWait) SettingsIndexText.downloadsNewer else SettingsIndexText.downloadsLine, LucideIcons.Download, it, SettingsIndexText.searchDownloads)) }
            add(SettingsItem(SettingsIndexText.backup, SettingsIndexText.backupLine, LucideIcons.Archive, links.openBackup, SettingsIndexText.searchBackup))
        }),
        SettingsGroup(SettingsIndexText.about, listOf(
            SettingsItem(SettingsIndexText.theName, SettingsIndexText.theNameLine(settings.welcomeScene.label), LucideIcons.PlayFilled, links.openSignature,
                SettingsIndexText.searchTheName + " " + WelcomeScene.entries.joinToString(" ") { it.label }),
            SettingsItem(SharedPagesText.thanks, SettingsIndexText.creditsLine, LucideIcons.ScrollText, links.openCredits, SettingsIndexText.searchCredits),
            SettingsItem(SettingsIndexText.checkArabic, SettingsIndexText.checkArabicLine, LucideIcons.FileCheck, links.openTextCheck, SettingsIndexText.searchCheckArabic),
            SettingsItem(SharedPagesText.knownMistakes, SettingsIndexText.mistakesLine, LucideIcons.CircleAlert, links.openMistakes, SettingsIndexText.searchMistakes),
            SettingsItem(SettingsIndexText.privacy, SettingsIndexText.privacyLine, LucideIcons.ShieldCheck, links.openPrivacy, SettingsIndexText.searchPrivacy),
            SettingsItem(SettingsIndexText.contact, SettingsIndexText.contactLine, LucideIcons.Mail, links.openContact, SettingsIndexText.searchContact),
        )),
    )
}
