package com.example.quran.feature.player

import com.example.quran.core.design.components.controls.seek.selector.SelectorChoice
import com.example.quran.feature.player.bar.PlayerBar
import com.example.quran.core.design.scene.window.SceneView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.SurahLookup
import com.example.quran.core.audio.SurahSummary
import com.example.quran.core.audio.resting.resting
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.BarStand
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SurahInfo
import com.example.quran.core.settings.ReadingSettings
import com.example.quran.feature.player.sheet.face.AyahLens
import com.example.quran.feature.player.sheet.PlayerActions
import com.example.quran.feature.player.sheet.TransportActions
import com.example.quran.feature.player.sheet.pages.heard.HeardChoice
import com.example.quran.feature.player.sheet.pages.PlayerOptions
import com.example.quran.feature.player.sheet.PlayerSheet
import com.example.quran.feature.player.sheet.pages.SurahSteps
import com.example.quran.core.contact.report.ReportFacts
import com.example.quran.core.audio.spoken.TranslationVoice

/**
 * The player bar under the screens. It slides in while something is loaded and keeps showing the last thing while it
 * slides out, both at the pace of [motionSpec] (at once when the device asks for less motion). When the screen above has a picture of its own, [onStand] says how the bar stands on it ([PlayerBar]). The bar names the surah
 * with [surahName] and shows the face of the reciter through [reciterMark] (the face belongs to another feature, so the screen that joins them hands it in). A tap on Home calls [onOpenReader], a pull up or a tap elsewhere calls [onOpen], a sideways slide on
 * them moves the recitation to another ayah ([PlaybackController.goToAyah], which keeps a paused recitation paused).
 */
@Composable
fun PlayerBarHost(
    state: PlayerState,
    surahName: (Int) -> String,
    reciterMark: @Composable (Reciter) -> Unit,
    player: PlaybackController,
    onOpen: () -> Unit,
    onOpenReader: ((AyahRef) -> Unit)?,
    modifier: Modifier = Modifier,
    onStand: () -> BarStand? = { null },
    selector: SelectorChoice = SelectorChoice(),
) {
    var lastShown by remember { mutableStateOf<PlayerState>(PlayerState.Idle) }
    if (state !is PlayerState.Idle) lastShown = state
    AnimatedVisibility(
        visible = state !is PlayerState.Idle,
        modifier = modifier,
        enter = expandVertically(motionSpec()) + fadeIn(motionSpec()),
        exit = shrinkVertically(motionSpec()) + fadeOut(motionSpec()),
    ) {
        val shown = lastShown
        val surah = when (shown) {
            is PlayerState.Playing -> shown.ayah.surah
            is PlayerState.Problem -> shown.ayah.surah
            is PlayerState.Preparing -> shown.ayah.surah
            is PlayerState.Resting -> shown.ayah.surah
            PlayerState.Idle -> return@AnimatedVisibility
        }
        PlayerBar(
            state = shown,
            surahName = surahName(surah),
            reciterMark = reciterMark,
            onToggle = player::toggle,
            onClose = player::stop,
            onOpen = {
                player.loadResting()
                onOpen()
            },
            onOpenReader = onOpenReader,
            onRetry = player::retry,
            onStand = onStand,
            selector = selector,
            onGoToAyah = player::goToAyah,
        )
    }
}

/** The seek bar and the buttons of the recitation that [playing] shows, for the sheet and for the full view. */
internal fun PlaybackController.transport(playing: PlayerState.Playing) = TransportActions(
    onToggle = ::toggle,
    recordingTime = { recordingClock.read(playing) },
    seekRecording = { recordingClock.seek(playing, it) },
    onSkipBy = ::skipBy,
    onGoToAyah = ::goToAyah,
)

/** Where the reader shows what plays: the ayah that is recited, or the first of its surah for a recitation that cannot say which ayah it is at. */
fun PlayerState.Playing.readerPlace(): AyahRef = if (following) ayah else AyahRef(ayah.surah, 1)

/**
 * The content of the full player sheet for what plays now, with the surah names it needs worked out from [metadata] and the
 * choices that are kept in the [settings], changed through [onChangeSettings]. [reciterMark] draws the face of the reciter and [ayahLens] the ayat around the one that is recited, both made by the
 * screens that join the player to the reciters and to the reader. [homeScene] is made by the screens too, from the home's picture and the sky of the hour. It shows nothing while the player is not playing (a problem has only the bar, with its close button).
 */
@Composable
fun PlayerSheetContent(
    state: PlayerState,
    metadata: QuranMetadata,
    player: PlaybackController,
    settings: ReadingSettings,
    onChangeSettings: ((ReadingSettings) -> ReadingSettings) -> Unit,
    reciterMark: @Composable (Reciter, Dp) -> Unit,
    ayahLens: AyahLens?,
    /** Shows the reader at the ayah that plays (a recitation that cannot say which ayah it is at gives the first of its surah); the sheet closes behind it. */
    onShowInReader: (AyahRef) -> Unit,
    onGoToSurah: (SurahInfo) -> Unit,
    onGoToASurah: () -> Unit,
    onOpenReciters: () -> Unit,
    /** Opens the downloads of a translation that is read aloud, or null where nothing can be downloaded. */
    onKeepTranslation: ((TranslationVoice) -> Unit)?,
    onClose: () -> Unit,
    onFullScreen: () -> Unit,
    /** The home's picture at this hour, or null when it is paper; the head stands on it while [ReadingSettings.playerScene] is on. */
    homeScene: SceneView?,
    /** What a letter about a mistake says by itself. */
    report: ReportFacts,
) {
    val playing = state as? PlayerState.Playing ?: return
    val surah = metadata.surah(playing.ayah.surah)
    PlayerSheet(
        state = playing,
        surahName = surah.transliteratedName,
        reciterMark = reciterMark,
        ayahLens = ayahLens,
        steps = SurahSteps.of(metadata, surah.number),
        actions = PlayerActions(
            transport = player.transport(playing),
            onShowInReader = { onShowInReader(playing.readerPlace()) },
            onGoToSurah = onGoToSurah,
            onGoToASurah = onGoToASurah,
            onOpenReciters = onOpenReciters,
            onStop = {
                player.stop()
                onClose()
            },
            onClose = onClose,
            onFullScreen = onFullScreen,
        ),
        options = PlayerOptions(
            afterSurah = settings.afterSurah,
            onAfterSurah = { choice -> onChangeSettings { it.copy(afterSurah = choice) } },
            repeatEach = settings.repeatEach,
            onRepeatEach = { choice -> onChangeSettings { it.copy(repeatEach = choice) } },
            repeatRange = settings.repeatRange,
            onRepeatRange = { choice -> onChangeSettings { it.copy(repeatRange = choice) } },
            speed = settings.speed,
            onSpeed = { choice -> onChangeSettings { it.copy(speed = choice) } },
            sleepTimer = player.sleepTimer,
            onSleepAfter = player::sleepAfter,
            onSleepAtEnd = player::sleepAtEndOfSurah,
            onCancelSleep = player::cancelSleepTimer,
            heard = if (player.readsTranslations) HeardChoice(settings.listenTo, settings.translationVoice, settings.usedVoiceIds, player.streamsTranslations, onKeepTranslation) { listenTo, voice ->
                onChangeSettings { it.withHeard(listenTo, voice) }
            } else null,
            report = report,
            sceneShown = settings.playerScene.takeIf { homeScene != null },
            onSceneShown = { shown -> onChangeSettings { it.copy(playerScene = shown) } },
        ),
        scene = homeScene.takeIf { settings.playerScene },
    )
}

/**
 * Keeps the player's voice the one chosen in the settings (feature A4): when the reciter changes while something plays
 * or is paused, it carries on from the same ayah in the new voice, and stays paused if it was paused. The settings change
 * from the reading sheet, the menu or the player sheet, and all three end up here.
 */
@Composable
fun PlayerFollowsReciter(reciter: Reciter, metadata: QuranMetadata, player: PlaybackController) {
    LaunchedEffect(reciter.id) {
        val now = player.state.value
        if (now is PlayerState.Problem) {
            if (now.reciter != reciter) player.stop()
            return@LaunchedEffect
        }
        val held = when (now) {
            is PlayerState.Playing -> now.reciter to now.ayah
            is PlayerState.Preparing -> now.reciter to now.ayah
            is PlayerState.Resting -> now.reciter to now.ayah
            else -> return@LaunchedEffect
        }
        if (held.first == reciter) return@LaunchedEffect
        val surah = metadata.surah(held.second.surah)
        // The controller retains the range/span, completed rounds and pause across both recording shapes.
        player.changeReciter(reciter, surah.transliteratedName)
    }
}

/** Shows the recitation of the last visit in the bar, paused where it stopped, once in a process ([PlaybackController.memory]). */
@Composable
fun PlayerRemembers(reciter: Reciter, metadata: QuranMetadata, player: PlaybackController) {
    LaunchedEffect(player) { player.memory?.recall()?.let { player.rest(metadata.resting(it, reciter)) } }
}

/**
 * Keeps the player's mode the one chosen in the settings (what is heard, what happens after a surah, how often each ayah and a chosen range are played and how fast, features A8, A9 and A14) and gives it the names and
 * sizes of the surahs, so it can go on to the next one by itself, also while the screen is off.
 */
@Composable
fun PlayerFollowsSettings(settings: ReadingSettings, metadata: QuranMetadata, player: PlaybackController) {
    LaunchedEffect(metadata) {
        player.surahLookup = SurahLookup { number -> metadata.surah(number).let { SurahSummary(it.transliteratedName, it.ayahCount) } }
    }
    LaunchedEffect(settings.playMode) {
        player.setMode(settings.playMode)
    }
}
