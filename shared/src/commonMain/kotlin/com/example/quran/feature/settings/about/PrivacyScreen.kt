package com.example.quran.feature.settings.about

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsAboutPrivacyText

/**
 * What the app keeps and what leaves the phone (feature SD10), in plain words. About the internet it states principles and never when the app goes online (owner, 2026-12-11):
 * a list of occasions ties the app's hands and goes stale with every feature. What must stay true whatever is added: nothing about the reader is sent, what is asked of whom
 * is only a file, and Wi-Fi only holds for every request. The Android app asks for the internet permission and the current connection for that choice (PrivacyClaimTest keeps that so).
 *
 * The page opens with its answer, what leaves the phone, on a card, and "When the app uses the internet" follows at once because the card says "as the next part says". Then what stays, then one part
 * for each thing the reader can do. Every claim is a paragraph of its own (the layout is in PrivacySections.kt, the words are all here, where PrivacyClaimTest reads them).
 *
 * The words leave room, as on the website's privacy page (owner, 2026-12-17): the principles are promised (no account, no tracking, no ads, nothing the reader reads,
 * saves or writes is sent), the rest is said as how the app works today, with no "only", "never", "nowhere" or closed lists and numbers that tie the app's hands.
 */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    PageScaffold(title = SettingsAboutPrivacyText.title, onBack = onBack) {
        NoWidowText(SettingsAboutPrivacyText.lead, QuranTheme.typography.entry)

        VerdictCard(
            title = SettingsAboutPrivacyText.leavesPhone,
            headline = SettingsAboutPrivacyText.noTracking,
            text = SettingsAboutPrivacyText.notSent,
        )
        PrivacySection(
            title = SettingsAboutPrivacyText.internet,
            paragraphs = listOf(
                SettingsAboutPrivacyText.fetches,
                SettingsAboutPrivacyText.gitHub,
                SettingsAboutPrivacyText.whatPlacesSee,
                SettingsAboutPrivacyText.checked,
                SettingsAboutPrivacyText.wifiOnly,
                SettingsAboutPrivacyText.wifiCheck,
            ),
        )
        PrivacySection(
            title = SettingsAboutPrivacyText.staysPhone,
            paragraphs = listOf(
                SettingsAboutPrivacyText.choicesInside,
                SettingsAboutPrivacyText.recitationsLocal,
                SettingsAboutPrivacyText.downloadsLocal,
                SettingsAboutPrivacyText.androidBackup,
            ),
            first = { KeptList(KEPT) },
        )
        PrivacySection(
            title = SettingsAboutPrivacyText.prayerTimes,
            paragraphs = listOf(
                SettingsAboutPrivacyText.prayerPlace,
                SettingsAboutPrivacyText.usePlace,
                SettingsAboutPrivacyText.placeStays,
                SettingsAboutPrivacyText.qibla,
                SettingsAboutPrivacyText.savedPlaces,
            ),
        )
        PrivacySection(
            title = SettingsAboutPrivacyText.call,
            paragraphs = listOf(
                SettingsAboutPrivacyText.callIs,
                SettingsAboutPrivacyText.callAsks,
                SettingsAboutPrivacyText.countdown,
                SettingsAboutPrivacyText.recordingPlays,
                SettingsAboutPrivacyText.allowed,
                SettingsAboutPrivacyText.lockScreen,
                SettingsAboutPrivacyText.overApps,
                SettingsAboutPrivacyText.callList,
                SettingsAboutPrivacyText.callListGone,
            ),
        )
        PrivacySection(
            title = SettingsAboutPrivacyText.calendar,
            paragraphs = listOf(
                SettingsAboutPrivacyText.calendarLocal,
                SettingsAboutPrivacyText.calendarNotices,
                SettingsAboutPrivacyText.calendarChoices,
            ),
        )
        PrivacySection(title = SettingsAboutPrivacyText.copy, paragraphs = listOf(SettingsAboutPrivacyText.copyTo))
        PrivacySection(
            title = SettingsAboutPrivacyText.share,
            paragraphs = listOf(SettingsAboutPrivacyText.shareTo),
        )
        PrivacySection(
            title = SettingsAboutPrivacyText.shareImage,
            paragraphs = listOf(
                SettingsAboutPrivacyText.shareImageTo,
            ),
        )
        PrivacySection(
            title = SettingsAboutPrivacyText.backup,
            paragraphs = listOf(
                SettingsAboutPrivacyText.backupHolds,
                SettingsAboutPrivacyText.backupWhere,
                SettingsAboutPrivacyText.backupLeavesOut,
                SettingsAboutPrivacyText.plainBackup,
            ),
        )
        PrivacySection(
            title = SettingsAboutPrivacyText.writing,
            paragraphs = listOf(
                SettingsAboutPrivacyText.gitHubPublic,
                SettingsAboutPrivacyText.emailVersions,
                SettingsAboutPrivacyText.contactPage,
                SettingsAboutPrivacyText.letterHolds,
                SettingsAboutPrivacyText.letterFromAyah,
                SettingsAboutPrivacyText.letterReaches,
            ),
        )
    }
}

// What the app writes on the phone, one row each. The words are those of the sentence of fifteen lines that stood here, cut at its commas; the three "if you use" rows keep theirs.
private val KEPT get() = listOf(
    SettingsAboutPrivacyText.keepsChoices,
    SettingsAboutPrivacyText.keepsWelcome,
    SettingsAboutPrivacyText.keepsPlace,
    SettingsAboutPrivacyText.keepsSaved,
    SettingsAboutPrivacyText.keepsColours,
    SettingsAboutPrivacyText.keepsNotes,
    SettingsAboutPrivacyText.keepsCollections,
    SettingsAboutPrivacyText.keepsGoal,
    SettingsAboutPrivacyText.keepsSearches,
    SettingsAboutPrivacyText.keepsPrayer,
    SettingsAboutPrivacyText.keepsCalendar,
    SettingsAboutPrivacyText.keepsCall,
)
