package com.example.quran.feature.settings.about

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.theme.QuranTheme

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
    PageScaffold(title = "Privacy", onBack = onBack) {
        NoWidowText("What you read and save is yours. This is what the app does with it.", QuranTheme.typography.entry)

        VerdictCard(
            title = "What leaves your phone",
            headline = "No account, no tracking, no ads and no analytics.",
            text = "The app does not send what you read, saved or wrote. It does use the internet to fetch files, as the next part says.",
        )
        PrivacySection(
            title = "When the app uses the internet",
            paragraphs = listOf(
                "The app fetches what it needs to work, such as Arabic (Quran), translations, recitations, fonts, pictures and app files. It fetches them from their sources or from Tatmain's own server, by itself or when you ask.",
                "The GitHub version also asks GitHub from time to time whether there is a newer release.",
                "Each place asked sees what any website sees: your phone's internet address, which file was asked for, and the name of the app with our contact address so that it can write to us. What you read, saved or wrote is not part of the request.",
                "A file you download is checked against what the app expects before it is used, and one that does not match is thrown away.",
                "If you choose Wi-Fi only, the app waits with fetching files until your phone is on Wi-Fi. It is off until you choose it.",
                "To know, the app checks whether your current connection is Wi-Fi. It does not read network names or nearby networks, and does not send this. Your choice stays on your phone.",
            ),
        )
        PrivacySection(
            title = "What stays on your phone",
            paragraphs = listOf(
                "Your choices and personal data live inside the app, in its settings file and database. You can clear the recent searches on the home screen at any time.",
                "A recitation you downloaded plays from the file on your phone, with no internet.",
                "What you download on the Downloads page is a file in the app's own folder on your phone. You can remove it there again.",
                "On Android your phone can also back these files up to your own Google account, if you switched the phone's backup on in its settings. The app does not send them itself, and the recitations and what you downloaded are left out of that backup.",
            ),
            first = { KeptList(KEPT) },
        )
        PrivacySection(
            title = "When you use the prayer times",
            paragraphs = listOf(
                "You choose a city from a list that is inside the app, or you type the coordinates of your place, or you tap Use my place. The app works the times out on your phone from the position of the sun, with no internet, and does not ask a server for them.",
                "Use my place asks your phone where it is when you tap it, after your phone has asked you. The app asks for the approximate place, not the exact one, and not in the background.",
                "The reading stays on your phone: the app keeps the place, to about a kilometre, as the place you chose, and does not send it. If you say no, your place is not read, and you can choose a city or type the coordinates instead.",
                "On the Qibla page, Check current location asks for your approximate location once. It stays on this page and does not change your prayer times. The compass uses your phone’s sensors only while the page is open.",
                "Your saved places and the minutes for each stay in the app's private storage. You can switch, rename or delete them on the Place page. The way of calculating stays with your other reading choices.",
            ),
        )
        PrivacySection(
            title = "When you use the call to prayer",
            paragraphs = listOf(
                "The call is a notice on your phone at the time of each prayer you turned on, and a reminder before it if you chose one. The times are the ones the prayer times page works out on your phone, so the app does not ask a server for them or send them.",
                "For the call the app asks to show notices, to set an alarm at the exact minute, and to set the alarms again after your phone restarts.",
                "If you turn on the live prayer countdown, the app asks Android to keep the countdown in view as a live notification.",
                "An adhan recording plays from the checked file on your phone, with a visible Stop action. The phone stays awake while the recording plays, and the app does not record anything.",
                "Your phone asks you for the notices, and you allow the exact alarms in its settings, where the page of the call shows you the way. You can take each of them away there at any time, and the app then says plainly that no call is set. It does not set a late call in its place.",
                "If you turn on the lock screen player, Android may wake the screen and show the prayer while the Adhan plays. You can turn this off in the Adhan screen settings.",
                "Open over other apps asks for Android’s Appear on top permission. Tatmain uses it only to open the player when a scheduled Adhan starts. It does not read the app underneath.",
                "The app keeps the calls that are still to come, for the next few days, as a short list in a small file inside the app: the name of the prayer, the time and the name of the place you chose.",
                "A call is taken out of the list when it has come, the whole list when you turn the calls off, and the list is left out of the phone's backup.",
            ),
        )
        PrivacySection(
            title = "When you use the calendar",
            paragraphs = listOf(
                "The dates are worked out on your phone from rules and tables inside the app, with no internet and without asking a server.",
                "Calendar notices use the same notice permission and restart handling, with a separate quiet channel and approximate daytime reminders for the dates you choose. They need no exact alarm. The scheduled dates and source notes stay in a small file on your phone, excluded from backup; your chosen days stay with the calendar settings. The app does not send them.",
                "The way you count the months, the days you adjust them by and the day your weeks begin on are kept in the same small file as your reading choices.",
            ),
        )
        PrivacySection(title = "When you copy an ayah", paragraphs = listOf("The text goes to your phone's clipboard."))
        PrivacySection(
            title = "When you share an ayah",
            paragraphs = listOf("The text goes to the app you choose in your phone's share sheet, after you press Share. What that app does with it is up to that app."),
        )
        PrivacySection(
            title = "When you share an ayah as an image",
            paragraphs = listOf(
                "The picture is made on your phone and goes to the app you choose in your phone's share sheet, after you press Share the image. The app keeps the last picture in its own private temporary folder.",
            ),
        )
        PrivacySection(
            title = "When you back up",
            paragraphs = listOf(
                "A protected backup can hold your saved items, notes, reading position and settings. You can include your prayer places and recent activity separately. Both start off. Your phone’s own backup and device transfer have separate settings.",
                "Choose where to keep your file. If you choose a cloud drive, it receives the protected file. Tatmain cannot recover your password. Keep the password somewhere safe.",
                "The file can list your downloads and widget designs. It leaves out the recordings themselves. You decide what to download after restoring.",
                "The older personal backup is plain text. Anyone who can open it can read your notes. Copy sends that text to your clipboard. Share sends it to the app you choose.",
            ),
        )
        PrivacySection(
            title = "When you write to us",
            paragraphs = listOf(
                "The feedback links open GitHub. Anyone can read what you post there. For a private message, choose Write to us instead.",
                "The feedback email draft includes the app and Android versions on Android. You can remove them before sending.",
                "On the Contact us page you choose what your letter is about, and your own email app opens with a letter already started. The app does not send the letter: it goes from your email app when you press send.",
                "The started letter holds our address, a subject and a few lines for you to fill in. If you come from a check of the text that failed, it also holds what the check found. It does not include what you read or saved.",
                "If you write to us from an ayah, the letter also holds which ayah it is, the reciter and the translations chosen in the app, and the version of the app. You see all of it before you send it.",
                "What you write, and the address you write from, reach us and your email provider, as with any email.",
            ),
        )
    }
}

// What the app writes on the phone, one row each. The words are those of the sentence of fifteen lines that stood here, cut at its commas; the three "if you use" rows keep theirs.
private val KEPT = listOf(
    "Your reading choices",
    "That you have seen the welcome page",
    "The place where you stopped and the places before it",
    "The ayat you saved",
    "The colours you marked ayat with",
    "The notes you wrote",
    "The collections you made",
    "A reading goal and the days you marked on it",
    "The places and words you searched for lately",
    "If you use the prayer times, the place you chose and the way you calculate them",
    "If you use the calendar, the way you count the months and the days you adjust them by",
    "If you use the call to prayer, which prayers you turned on and how long before them you want a reminder",
)
