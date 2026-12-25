package com.example.quran.feature.settings.about

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The privacy page says the app fetches files and sends nothing about the reader, and what it asks the phone for. That stays true only while the Android app asks for
 * the internet permission and the current connection for the Wi-Fi-only choice. No nearby-network or SSID access is needed. The prayer place and call permissions are accounted for separately. This fails the day someone adds another:
 * change the privacy page first (feature SD10), then this test, in the same change.
 */
class PrivacyClaimTest {
    // The tests run from the shared module folder, the Android app sits beside it.
    private val manifest = File("../androidApp/src/main/AndroidManifest.xml").readText()

    private fun permissions(): List<String> = Regex("""<uses-permission\s+android:name="([^"]+)"""").findAll(manifest).map { it.groupValues[1] }.toList()

    @Test
    fun theAndroidAppAsksForTheInternetAndNothingThatReachesFurther() {
        val allowed = setOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.FOREGROUND_SERVICE",
            "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
            "android.permission.WAKE_LOCK",
            // Only the approximate place, only when the reader taps Use my place: the privacy page says so (When you use the prayer times).
            "android.permission.ACCESS_COARSE_LOCATION",
            // The call to prayer: a notice at the minute (notices, an alarm at the exact minute, and setting the alarms again after a restart). None of them reaches the network, and the
            // privacy page says what each is for (When you use the call to prayer).
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.POST_PROMOTED_NOTIFICATIONS",
            "android.permission.USE_FULL_SCREEN_INTENT",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.SCHEDULE_EXACT_ALARM",
            "android.permission.RECEIVE_BOOT_COMPLETED",
        )
        assertTrue("android.permission.INTERNET" in permissions(), "the downloads need the internet permission and the privacy page says so")
        assertEquals(emptySet(), permissions().toSet() - allowed, "AndroidManifest.xml asks for a permission that PrivacyScreen does not account for. Update the privacy page first.")
        assertTrue("android.permission.ACCESS_NETWORK_STATE" in permissions(), "Wi-Fi-only downloads need the default connection state")
    }

    @Test
    fun thePrivacyPageNoLongerSaysTheAppCannotReachTheInternet() {
        val page = File("src/commonMain/kotlin/com/example/quran/feature/settings/about/PrivacyScreen.kt").readText()
        assertFalse("no way to reach the internet" in page, "the privacy page still says the app cannot reach the internet")
        assertTrue("When the app uses the internet" in page, "the privacy page has no part about the internet")
        assertTrue("from their sources or from Tatmain's own server" in page, "the page says who is asked for files")
        assertTrue("No account, no tracking, no ads and no analytics." in page, "the page says what leaves the phone")
        assertTrue("It is off until you choose it." in page, "Wi-Fi only is not on by itself, and the page says so")
        assertTrue("does not read network names or nearby networks" in page, "connection-state access is limited to the Wi-Fi only choice")
    }

    // The page states principles, never when the app goes online (owner, 2026-12-11): such a promise breaks with the next feature without anyone noticing.
    @Test
    fun thePrivacyPageMakesNoPromiseAboutWhenTheAppGoesOnline() {
        val page = File("src/commonMain/kotlin/com/example/quran/feature/settings/about/PrivacyScreen.kt").readText()
        assertEquals(emptyList(), listOf("only when you ask", "on its own", "on the first start", "at every start").filter { it in page })
    }

    @Test
    fun thePrivacyPageSaysWhatIsKeptOfTheCalendarChoices() {
        val page = File("src/commonMain/kotlin/com/example/quran/feature/settings/about/PrivacyScreen.kt").readText()
        assertTrue("When you use the calendar" in page, "the calendar keeps choices of the reader, so the privacy page has to say where and that no server is asked")
        assertTrue("with no internet and without asking a server" in page)
        assertTrue("If you use the calendar, the way you count the months and the days you adjust them by" in page, "the list of what stays on the phone names the calendar choices")
    }

    @Test
    fun thePrivacyPageSaysWhatTheAppDoesWithThePlaceOfThePrayerTimes() {
        val page = File("src/commonMain/kotlin/com/example/quran/feature/settings/about/PrivacyScreen.kt").readText()
        assertTrue("When you use the prayer times" in page, "the prayer times read a place, so the privacy page has to say what happens to it")
        assertTrue("On the Qibla page" in page && "does not change your prayer times" in page)
        assertTrue("Use my place asks your phone where it is when you tap it" in page, "the app asks for the place of the phone, so the privacy page has to say when and what is kept")
        assertTrue("approximate place, not the exact one" in page && "not in the background" in page, "the privacy page says which place the app asks for")
    }

    @Test
    fun thePrivacyPageSaysWhatTheCallToPrayerAsksForAndKeeps() {
        val page = File("src/commonMain/kotlin/com/example/quran/feature/settings/about/PrivacyScreen.kt").readText()
        assertTrue("live prayer countdown" in page && "live notification" in page)
        assertTrue("When you use the call to prayer" in page, "the call to prayer asks for notices and alarms and keeps a list, so the privacy page has to say so")
        assertTrue("to show notices, to set an alarm at the exact minute, and to set the alarms again after your phone restarts" in page, "the privacy page names the three permissions of the call")
        assertTrue("the name of the prayer, the time and the name of the place you chose" in page && "left out of the phone's backup" in page, "the privacy page says what the list of calls holds and that it is not backed up")
        // The list of calls must really stay out of both kinds of the system's backup, as the page says.
        val full = File("../androidApp/src/main/res/xml/backup_rules.xml").readText()
        val extraction = File("../androidApp/src/main/res/xml/data_extraction_rules.xml").readText()
        assertTrue("""<exclude domain="sharedpref" path="call_notices.xml" />""" in full, "backup_rules.xml must leave the list of calls out")
        assertEquals(2, Regex("""<exclude domain="sharedpref" path="call_notices.xml" />""").findAll(extraction).count(), "data_extraction_rules.xml must leave the list out of the cloud backup and of the transfer")
        assertFalse("android.permission.USE_EXACT_ALARM" in manifest, "USE_EXACT_ALARM is granted without the reader and Google Play limits it to alarm and calendar apps: not read yet, see Azan/notifications_And_Alarms.md")
    }

    @Test
    fun theAppAsksForTheApproximatePlaceAndNeverTheExactOneOrTheBackground() {
        assertTrue("android.permission.ACCESS_COARSE_LOCATION" in permissions(), "Use my place needs the approximate permission")
        assertFalse("ACCESS_FINE_LOCATION" in manifest, "the privacy page says the app never asks for the exact place")
        assertFalse("ACCESS_BACKGROUND_LOCATION" in manifest, "the privacy page says the app never asks in the background")
        // No library may bring the exact permission in through the merged manifest: this test cannot see that, the release build is checked by hand (Project_Manag/Docs/Azan/Prayer_Times/place_Sources.md).
    }

    @Test
    fun thePrivacyPageSaysWhatWritingToUsSendsAndWhatTheAppNamesItselfInDownloads() {
        val page = File("src/commonMain/kotlin/com/example/quran/feature/settings/about/PrivacyScreen.kt").readText()
        assertTrue("When you write to us" in page && "The app does not send the letter" in page && "when you press send" in page, "the contact page opens the reader's email app, so the privacy page has to say who sends the letter")
        // The internet part says the app names itself with the contact address; that must really be the user agent of both ways to fetch a file.
        assertTrue("the name of the app with our contact address" in page)
        val fetcher = File("src/commonMain/kotlin/com/example/quran/core/download/transfer/KtorFileFetcher.kt").readText()
        val streaming = File("../androidApp/src/main/kotlin/com/example/quran/audio/streaming/ProviderConnection.kt").readText()
        assertTrue("contact: \${SupportContact.EMAIL}" in fetcher && "contact: \${SupportContact.EMAIL}" in streaming, "both ways to fetch a file name the app with the contact address, as the privacy page says")
    }
}
