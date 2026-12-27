package com.example.quran.entries

import com.example.quran.core.home.HomeContent
import androidx.navigation3.runtime.NavKey
import com.example.quran.AppActions
import com.example.quran.PlatformServices
import com.example.quran.core.app.AppState
import com.example.quran.core.app.PersonalState
import com.example.quran.feature.reader.offer.TranslationOffer
import com.example.quran.navigation.goOnTo
import com.example.quran.navigation.replaceTopWith
import com.example.quran.navigation.showAllSurahs
import com.example.quran.navigation.Route
import com.example.quran.navigation.SettingsTopicPage
import com.example.quran.feature.settings.SettingsTopic
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.download.kinds.RecitationPacks
import com.example.quran.core.download.kinds.JuzPacks
import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.need.NeedMemory
import com.example.quran.core.download.need.ResourceNeed
import com.example.quran.core.model.AyahRef
import com.example.quran.core.settings.withChosenTranslation
import com.example.quran.core.updates.Update
import com.example.quran.core.updates.Updates
import com.example.quran.feature.calendar.CalendarControl
import com.example.quran.feature.home.HomeControl
import com.example.quran.feature.prayer.PrayerControl
import com.example.quran.core.audio.spoken.ListenTo
import com.example.quran.core.audio.spoken.TranslationVoice
import com.example.quran.core.download.kinds.SpokenPacks

/**
 * Everything the screens of the app are wired from, handed to the entries of each area (Quran, Settings, prayer and calendar, what the reader owns). The features never import each
 * other, so what one needs from another (the reader's audio, the quick sheet, the menu's topics) is put together in these entries and not in the features.
 *
 * The entries get it as a `State` and read it inside the screen, never at the moment the entries are made: Navigation 3 keeps the content of an entry that is on screen, so a
 * value captured when the entries are made would stay the one the screen was first drawn with (a highlight the reader just made would not show).
 */
internal class ScreenWiring(
    val state: AppState.Ready,
    /** Where the reader is now, for the card of the main menu and the "continue reading" place of the All surahs page and the reading goal. */
    val position: AyahRef?,
    /** The places the reader was at lately, newest first, for the history on the All surahs page. */
    val recentPlaces: List<AyahRef>,
    /** What the reader owns besides the saved places: highlights, notes, collections and the reading goal. */
    val personal: PersonalState,
    val player: PlaybackController,
    val playerState: PlayerState,
    val actions: AppActions,
    /** What the device brings: sharing, the backup file, keeping the screen on, the day it is now. */
    val platform: PlatformServices,
    /** The choices of the prayer times, the way to change them and the clock of the phone. */
    val prayer: PrayerControl,
    /** The choices of the Islamic calendar, the way to change them and the clock of the phone. */
    val calendar: CalendarControl,
    /** The choices of the home: the starting picture and what each slide brings. */
    val home: HomeControl,
    /** The look of the adhan screen and the way to change it. */
    val adhanLook: com.example.quran.feature.prayer.adhan.AdhanLookControl,
    /** The asks about missing downloads the reader said "Not now" to, and the way to say it (smart capture, Project_Manag/Docs/Design/Navigation/downloads_Center.md). */
    val needs: NeedMemory,
    val declineNeed: (ResourceNeed, List<DownloadPack>) -> Unit,
    /** A newer published version of the app, for its line in About the app, or null ([com.example.quran.feature.settings.about.news.waitingUpdate]). */
    val update: String?,
    /** What on the phone has a newer version, or null where the app cannot download. */
    val contentUpdates: Updates?,
    /** Those that wait now, so a page can say so without following them itself. */
    val waitingUpdates: List<Update>,
    /** The translation in the language of the phone that is offered while reading, or null. */
    val translationOffer: TranslationOffer?,
    private val backStack: MutableList<NavKey>,
) {
    fun open(route: Route) {
        backStack.goOnTo(route)
    }

    fun back() {
        backStack.removeLastOrNull()
    }

    /**
     * Goes to [route]: back to it when it is the page right behind this one (the reader came from it, so Back does the same), otherwise on to it. A link that says "back to" a page never piles the
     * same page up twice, and always ends on that page.
     */
    fun backOrOpen(route: Route) {
        if (backStack.getOrNull(backStack.lastIndex - 1) == route) back() else open(route)
    }

    /** Back to the page of all surahs when it lies below, otherwise on to it ([showAllSurahs]). */
    fun showAllSurahs() = backStack.showAllSurahs(onHomeSlide = home.slides.slide?.content == HomeContent.Quran)

    /** The screen on top gives its place to [route] in one step, so back from it does not return to the screen that left (the welcome page that begins the reading). */
    fun replaceTop(route: Route) {
        backStack.replaceTopWith(route)
    }

    /** Hears the translation of [voice], after the Arabic unless the listener had chosen the translation alone. */
    fun hearWith(voice: TranslationVoice) = actions.changeSettings { it.withHeard(if (it.listenTo == ListenTo.Arabic) ListenTo.Both else it.listenTo, voice) }

    /** What a reader does with a pack that has arrived: a translation becomes the one that is read, a recitation is the voice that is heard. */
    val useDownloaded: (DownloadPack) -> Unit = { pack ->
        when (pack.kind) {
            AssetKind.Translation -> actions.changeSettings { it.withChosenTranslation(TranslationPacks.translationId(pack.id)) }
            AssetKind.Recitation -> actions.changeSettings {
                val reciter = if (pack.id.startsWith(JuzPacks.ID_PREFIX)) JuzPacks.reciterAndJuz(pack.id).first else RecitationPacks.reciterAndSurah(pack.id).first
                it.copy(reciterId = reciter)
            }
            AssetKind.SpokenTranslation -> hearWith(SpokenPacks.voiceOf(pack.id))
            AssetKind.Font -> open(SettingsTopicPage(SettingsTopic.Fonts))
            AssetKind.Adhan -> open(com.example.quran.navigation.PrayerCallPage)
            // The faces of all reciters are one pack: they show in the list of reciters, not on one reciter's photographs.
            AssetKind.Picture -> if (pack.id == com.example.quran.core.audio.faces.ReciterFaces.PACK_ID) open(com.example.quran.navigation.RecitersPage)
                else open(com.example.quran.navigation.ReciterPortraitsPage(pack.id.removePrefix("portraits:")))
            // A background, our painting or the website's, is chosen where every background is: on the home's Background tab (the adhan's page offers the same list, owner 2026-12-18).
            AssetKind.Background -> {
                check(pack.id.startsWith("background:") || pack.id.startsWith("landscape:")) { "A pack of the kind Background is a painting (landscape:) or a website background (background:), not ${pack.id}" }
                open(com.example.quran.navigation.HomePicturePage())
            }
            AssetKind.QuranText -> error("The Quran text is not something to choose, it is what the app reads: ${pack.id}")
        }
    }
}
