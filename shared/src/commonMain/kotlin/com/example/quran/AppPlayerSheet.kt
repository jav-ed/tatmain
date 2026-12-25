package com.example.quran

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.app.AppState
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.design.components.sheets.SheetHost
import com.example.quran.core.design.marks.ReciterPortrait
import com.example.quran.core.design.scene.window.SceneView
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SurahInfo
import com.example.quran.core.scene.painted.readyPlaces
import com.example.quran.entries.ScreenWiring
import com.example.quran.entries.home.rememberHomeMoment
import com.example.quran.entries.player.PlayerAyahLens
import com.example.quran.feature.player.PlayerSheetContent
import com.example.quran.feature.player.readerPlace
import com.example.quran.feature.player.sheet.OPEN_IN_READER
import com.example.quran.feature.surahsheet.SurahDoor
import com.example.quran.feature.surahsheet.SurahSheet
import com.example.quran.navigation.NavigationRequest
import com.example.quran.navigation.NavigationRequests
import com.example.quran.core.contact.report.ReportFacts

/**
 * Whether the full player is open over the screens, and whether it shows the list of surahs in its place. The sheet cannot open a page itself, the back stack is in the
 * screens: it asks through [requests], and a page asked for from the sheet closes it first.
 */
internal class PlayerSheetState(val requests: NavigationRequests) {
    var open by mutableStateOf(false)

    /** Whether the full view for listening stands over everything ([AppFullPlayer]). */
    var fullScreen by mutableStateOf(false)

    // The player's "Go to a surah" changes the sheet over to the one for moving between surahs; every opening of the sheet starts at the player again.
    var choosingSurah by mutableStateOf(false)

    fun openPlayer() {
        choosingSurah = false
        open = true
    }

    fun openFullScreen() {
        open = false
        fullScreen = true
    }

    fun ask(request: NavigationRequest) {
        open = false
        fullScreen = false
        requests.ask(request)
    }

    fun showInReader(place: AyahRef) = ask(NavigationRequest.ReaderAtAyah(place))
}

// The full player over the screens, or the list of surahs it changes over to. It stands in the app's Box, as every sheet host does.
@Composable
internal fun BoxScope.AppPlayerSheet(sheet: PlayerSheetState, playerState: PlayerState, state: AppState.Ready, player: PlaybackController, wiring: State<ScreenWiring>, actions: AppActions, inReader: Boolean) {
    val pullUp = (playerState as? PlayerState.Playing)?.takeUnless { sheet.choosingSurah || inReader }?.let { playing -> OPEN_IN_READER to { sheet.showInReader(playing.readerPlace()) } }
    // Going on to another surah starts it in the chosen voice and shows it in the reader.
    val playSurah = { surah: SurahInfo ->
        player.playFrom(state.settings.reciter, surah.number, surah.transliteratedName, 1, surah.ayahCount)
        sheet.requests.ask(NavigationRequest.ReaderAt(surah.number))
    }
    SheetHost(visible = sheet.open && playerState is PlayerState.Playing, onDismiss = { sheet.open = false }, onPullUp = pullUp) {
        val playing = playerState as? PlayerState.Playing
        if (sheet.choosingSurah && playing != null) {
            // Back leaves the list of surahs for the player, as it leaves a page of a door; without this it would go to the screen under the sheet and leave the sheet open.
            NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = true, onBackCompleted = { sheet.choosingSurah = false })
            SurahSheet(
                metadata = state.metadata,
                current = playing.ayah.surah,
                door = SurahDoor.Player,
                // Back to the player, which now plays the chosen surah.
                onChoose = { surah ->
                    playSurah(surah)
                    sheet.choosingSurah = false
                },
                onAllSurahs = { sheet.ask(NavigationRequest.AllSurahs) },
            )
        } else {
            // The head of the player stands on the home's own picture at this hour (owner, 2026-12-05): one library of scenes for every screen that shows one. Made only while the sheet is open.
            val homeMoment = rememberHomeMoment(wiring.value.prayer, wiring.value.calendar)
            // A chosen picture that is not on the phone yet shows the starting scene, as on the home.
            val homeScene = SceneView.of(wiring.value.home.settings.drawableWith(readyPlaces()).scene, homeMoment.sky)
            PlayerSheetContent(
                state = playerState,
                metadata = state.metadata,
                player = player,
                settings = state.settings,
                onChangeSettings = actions.changeSettings,
                reciterMark = { reciter, side -> ReciterPortrait(reciter, side) },
                // The ayat around the one that is recited are drawn here, where the player and the reader meet: the features never import each other.
                ayahLens = if (inReader) null else { ayah, onNow -> PlayerAyahLens(state, ayah, onNow) },
                onShowInReader = sheet::showInReader,
                onGoToSurah = playSurah,
                onGoToASurah = { sheet.choosingSurah = true },
                onOpenReciters = { sheet.ask(NavigationRequest.Reciters) },
                onKeepTranslation = if (state.downloads == null) null else { voice -> sheet.ask(NavigationRequest.KeepTranslation(voice.id)) },
                onClose = { sheet.open = false },
                onFullScreen = sheet::openFullScreen,
                homeScene = homeScene,
                report = ReportFacts.of(state.settings, state.translationChoices, wiring.value.platform.appVersion),
            )
        }
    }
}
