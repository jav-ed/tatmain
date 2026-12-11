package com.example.quran.feature.settings.about

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.theme.QuranTheme

/**
 * What the app keeps and what leaves the phone (feature SD10), in plain words. These statements have to stay true:
 * the day a feature uses the network for something new this page changes first. Today the Android app asks for the
 * internet permission for downloads, and the current connection for their Wi-Fi-only policy (PrivacyClaimTest keeps that so).
 *
 * The page opens with its answer, what leaves the phone, on a deep card, and "When you download" follows at once because the card says "as the next part says". Then what stays, then one part
 * for each thing the reader can do. Every claim is a paragraph of its own (the layout is in PrivacySections.kt, the words are all here, where PrivacyClaimTest reads them).
 */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    PageScaffold(title = "Privacy", onBack = onBack) {
        NoWidowText("What you read and save is yours. This is everything the app does with it.", QuranTheme.typography.entry)

        VerdictCard(
            title = "What leaves your phone",
            headline = "Nothing on its own. There is no account, no tracking and no ads.",
            text = "The app reaches the internet only when you ask for a download, as the next part says. The other way something leaves is a text you hand to another app yourself, below.",
        )
        PrivacySection(
            title = "When you download",
            paragraphs = listOf(
                "The app asks for the files in a download you choose. Fonts come from Tatmain's own file service. Translations and recordings come from the source shown before you download.",
                "That place sees the address your phone has on the internet, which file you asked for, and the name of the app with our contact address so that it can write to us, as any website does. Nothing about you, what you read or what you saved is sent.",
                "Each file is checked against what the app expects before it is used, and a file that does not match is thrown away.",
                "If you choose Wi-Fi only, the app checks whether your current connection is Wi-Fi. It does not read network names or nearby networks, and sends none of this anywhere. Your choice stays on your phone.",
            ),
        )
        PrivacySection(
            title = "What stays on your phone",
            paragraphs = listOf(
                "Your choices and personal data live inside the app, in its settings file and database. You can clear the recent searches on the home screen at any time.",
                "The app plays downloaded recitations from files on your phone. It does not stream a missing recording on its own.",
                "What you download on the Downloads page is a file in the app's own folder on your phone. You can remove it there again.",
                "On Android your phone can also back these files up to your own Google account, if you switched the phone's backup on in its settings. The app does not send them anywhere itself, and the recitations and what you downloaded are left out of that backup.",
            ),
            first = { KeptList(KEPT) },
        )
        PrivacySection(
            title = "When you use the prayer times",
            paragraphs = listOf(
                "You choose a city from a list that is inside the app, or you type the coordinates of your place, or you tap Use my place. The app works the times out on your phone from the position of the sun, with no internet, and never asks a server for them.",
                "Use my place asks your phone where it is, once, when you tap it, and only after your phone has asked you. The app asks for the approximate place only, never the exact one, and never in the background.",
                "The reading stays on your phone: the app keeps the place, to about a kilometre, as the place you chose, and sends it nowhere. If you say no, nothing is read, and you can choose a city or type the coordinates instead.",
                "Your saved places and the minutes for each stay in the app's private storage. You can switch, rename or delete them on the Place page. The way of calculating stays with your other reading choices.",
            ),
        )
        PrivacySection(
            title = "When you use the call to prayer",
            paragraphs = listOf(
                "The call is a notice on your phone at the time of each prayer you turned on, and a reminder before it if you chose one. The times are the ones the prayer times page works out on your phone, so nothing is asked of a server and nothing is sent anywhere.",
                "For the call the app asks to show notices, to set an alarm at the exact minute, and to set the alarms again after your phone restarts.",
                "An adhan recording is downloaded only when you ask. Playback uses that checked file offline, with a visible Stop action. The phone stays awake only while the recording plays; nothing is recorded or sent anywhere.",
                "Your phone asks you for the notices, and you allow the exact alarms in its settings, where the page of the call shows you the way. You can take each of them away there at any time, and the app then says plainly that no call is set. It never sets a late call in its place.",
                "The app keeps the calls that are still to come, the next 7 days at most, as a short list in a small file inside the app: the name of the prayer, the time and the name of the place you chose.",
                "A call is taken out of the list when it has come, the whole list when you turn the calls off, and the list is left out of the phone's backup.",
            ),
        )
        PrivacySection(
            title = "When you use the calendar",
            paragraphs = listOf(
                "The dates are worked out on your phone from rules and tables inside the app, with no internet, and nothing is asked of a server.",
                "Calendar notices use the same notice permission and restart handling, with a separate quiet channel and approximate daytime reminders for the dates you choose. They need no exact alarm. The scheduled dates and source notes stay in a small file on your phone, excluded from backup; your chosen days stay with the calendar settings. Nothing is sent anywhere.",
                "The way you count the months, the days you adjust them by and the day your weeks begin on are kept in the same small file as your reading choices, and nowhere else.",
            ),
        )
        PrivacySection(title = "When you copy an ayah", paragraphs = listOf("The text goes to your phone's clipboard and nowhere else."))
        PrivacySection(
            title = "When you share an ayah",
            paragraphs = listOf("The text goes to the app you choose in your phone's share sheet, and only after you press Share. What that app does with it is up to that app."),
        )
        PrivacySection(
            title = "When you share an ayah as an image",
            paragraphs = listOf(
                "The picture is made on your phone and goes to the app you choose in your phone's share sheet, only after you press Share the image. The app keeps the last picture in its own temporary folder until you share another one, and nobody else can open that folder.",
            ),
        )
        PrivacySection(
            title = "When you back up",
            paragraphs = listOf(
                "The backup is one text with your saved ayat, highlights, notes, collections and reading goal, and no Quran text.",
                "When you press Copy it goes to your phone's clipboard, when you press Share it goes to the app you choose in the share sheet, and when you press Save as a file it goes to the place you pick in your phone's file chooser, which can be your phone or an account you chose there.",
                "When you open a backup file the app reads that one file and nothing else. After that it is yours to keep wherever you want, and anyone who reads it can read your notes.",
                "The app's backup file leaves your saved prayer places out. Your phone's own backup or transfer can include the app's private data, including places, if you allow it in your phone's settings.",
            ),
        )
        PrivacySection(
            title = "When you write to us",
            paragraphs = listOf(
                "On the Contact us page you choose what your letter is about, and your own email app opens with a letter already started. The app sends nothing: the letter goes from your email app, and only when you press send.",
                "The started letter holds our address, a subject and a few lines for you to fill in. It holds nothing about you, your phone or what you read.",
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
