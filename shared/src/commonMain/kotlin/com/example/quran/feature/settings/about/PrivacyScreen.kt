package com.example.quran.feature.settings.about

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.language.words.SettingsPrivacyText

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
    PageScaffold(title = SettingsPrivacyText.title, onBack = onBack) {
        NoWidowText(SettingsPrivacyText.lead, QuranTheme.typography.entry)

        VerdictCard(
            title = SettingsPrivacyText.leavesPhone,
            headline = SettingsPrivacyText.noTracking,
            text = SettingsPrivacyText.notSent,
        )
        PrivacySection(
            title = SettingsPrivacyText.internet,
            paragraphs = listOf(
                SettingsPrivacyText.fetches,
                SettingsPrivacyText.gitHub,
                SettingsPrivacyText.whatPlacesSee,
                SettingsPrivacyText.checked,
                SettingsPrivacyText.wifiOnly,
                SettingsPrivacyText.wifiCheck,
            ),
        )
        PrivacySection(
            title = SettingsPrivacyText.staysPhone,
            paragraphs = listOf(
                SettingsPrivacyText.choicesInside,
                SettingsPrivacyText.recitationsLocal,
                SettingsPrivacyText.downloadsLocal,
                SettingsPrivacyText.androidBackup,
            ),
            first = { KeptList(KEPT) },
        )
        PrivacySection(
            title = SettingsPrivacyText.prayerTimes,
            paragraphs = listOf(
                SettingsPrivacyText.prayerPlace,
                SettingsPrivacyText.usePlace,
                SettingsPrivacyText.placeStays,
                SettingsPrivacyText.qibla,
                SettingsPrivacyText.savedPlaces,
            ),
        )
        PrivacySection(
            title = SettingsPrivacyText.call,
            paragraphs = listOf(
                SettingsPrivacyText.callIs,
                SettingsPrivacyText.callAsks,
                SettingsPrivacyText.countdown,
                SettingsPrivacyText.recordingPlays,
                SettingsPrivacyText.allowed,
                SettingsPrivacyText.lockScreen,
                SettingsPrivacyText.overApps,
                SettingsPrivacyText.callList,
                SettingsPrivacyText.callListGone,
            ),
        )
        PrivacySection(
            title = SettingsPrivacyText.calendar,
            paragraphs = listOf(
                SettingsPrivacyText.calendarLocal,
                SettingsPrivacyText.calendarNotices,
                SettingsPrivacyText.calendarChoices,
            ),
        )
        PrivacySection(title = SettingsPrivacyText.copy, paragraphs = listOf(SettingsPrivacyText.copyTo))
        PrivacySection(
            title = SettingsPrivacyText.share,
            paragraphs = listOf(SettingsPrivacyText.shareTo),
        )
        PrivacySection(
            title = SettingsPrivacyText.shareImage,
            paragraphs = listOf(
                SettingsPrivacyText.shareImageTo,
            ),
        )
        PrivacySection(
            title = SettingsPrivacyText.backup,
            paragraphs = listOf(
                SettingsPrivacyText.backupHolds,
                SettingsPrivacyText.backupWhere,
                SettingsPrivacyText.backupLeavesOut,
                SettingsPrivacyText.plainBackup,
            ),
        )
        PrivacySection(
            title = SettingsPrivacyText.writing,
            paragraphs = listOf(
                SettingsPrivacyText.gitHubPublic,
                SettingsPrivacyText.emailVersions,
                SettingsPrivacyText.contactPage,
                SettingsPrivacyText.letterHolds,
                SettingsPrivacyText.letterFromAyah,
                SettingsPrivacyText.letterReaches,
            ),
        )
    }
}

// What the app writes on the phone, one row each. The words are those of the sentence of fifteen lines that stood here, cut at its commas; the three "if you use" rows keep theirs.
private val KEPT get() = listOf(
    SettingsPrivacyText.keepsChoices,
    SettingsPrivacyText.keepsWelcome,
    SettingsPrivacyText.keepsPlace,
    SettingsPrivacyText.keepsSaved,
    SettingsPrivacyText.keepsColours,
    SettingsPrivacyText.keepsNotes,
    SettingsPrivacyText.keepsCollections,
    SettingsPrivacyText.keepsGoal,
    SettingsPrivacyText.keepsSearches,
    SettingsPrivacyText.keepsPrayer,
    SettingsPrivacyText.keepsCalendar,
    SettingsPrivacyText.keepsCall,
)
