package com.example.quran.feature.prayer.adhan.player

import com.example.quran.core.design.scene.web.Dusk
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.language.words.PrayerAdhanPlayerText
import com.example.quran.core.scene.web.RequestBackgrounds
import com.example.quran.core.design.theme.ClaimFullScreen
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.buttons.SymbolButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.scene.SkyNow
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.prayer.adhan.*
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.feature.prayer.adhan.player.controls.ListeningControls
import com.example.quran.feature.prayer.adhan.player.controls.ListeningTrack
import com.example.quran.feature.prayer.adhan.player.controls.PlayerOptions
import com.example.quran.core.design.motion.rememberPlayerVisibility
import com.example.quran.core.design.scene.web.flag.FlagLayout
import com.example.quran.feature.prayer.call.CallControl
import com.example.quran.feature.prayer.call.voices.fitWords

/** The sheet stays mounted so Back, selection and rotation share one recording and one playback clock. */
@Composable
internal fun ListeningScreen(
    voice: AdhanVoice, context: Prayer?, player: AdhanPlayer, playback: AdhanPlayback,
    downloads: DownloadCenter, call: CallControl, sky: SkyNow, favourite: Boolean, onFavourite: () -> Unit,
    onToggle: () -> Unit, onSeek: (Int) -> Unit, action: @Composable () -> Unit, onCollapse: () -> Unit,
) = key(voice.id) {
    RequestBackgrounds(downloads)
    // The player takes the whole window: the recitation's reciter bar of the pages under it must not show here.
    ClaimFullScreen()
    val timeline by produceState<ListeningTimeline?>(null, downloads.timingSource, voice.id) { value = ListeningTimeline.load(voice, downloads.timingSource) }
    // The clock ticks ten times a second. Only what shows the time reads it (title, track, buttons), through `position`;
    // reading it here rebuilt the whole screen on every tick (about a fifth of the main thread, 2026-12-17).
    val progress = player.progress.collectAsState()
    val recording by rememberUpdatedState(playback.recordingId)
    val current: () -> AdhanProgress? = { progress.value?.takeIf { recording == voice.id } }
    val length by remember { derivedStateOf { current()?.lengthMs ?: voice.lengthMs } }
    var drag by remember { mutableStateOf<Int?>(null) }
    val position: () -> Int = remember { { drag ?: current()?.positionMs ?: 0 } }
    val dragging by remember { derivedStateOf { drag != null } }
    var browsing by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    var options by remember { mutableStateOf(false) }
    val panel = browsing || choosing
    val playing = playback is AdhanPlayback.Playing && playback.recordingId == voice.id
    val controlsState = rememberPlayerVisibility(!playing || options || panel || dragging)
    val quiet = controlsState.quiet
    fun back() {
        when {
            choosing -> choosing = false
            browsing -> browsing = false
            options -> options = false
            else -> onCollapse()
        }
    }
    val ready = playing || (playback is AdhanPlayback.Paused && playback.voiceId == voice.id)
    LaunchedEffect(ready) { if (!ready) browsing = false }
    val cues = timeline
    val index by remember(cues) { derivedStateOf { cues?.indexAt(position()) ?: 0 } }
    val fit = fitWords(voice, context)
    val type = QuranTheme.typography
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = panel || options, onBackCompleted = ::back)
    val observe = controlsState.observe.semantics { paneTitle = PrayerAdhanPlayerText.listening }
    AdhanStage(AdhanScene(downloads, call.look, call.home, sky), quiet, playing && !panel, observe, flag = FlagLayout.Listener) {
        if (panel) Spacer(Modifier.fillMaxSize().background(Dusk.sky.copy(alpha = .91f)))
        BoxWithConstraints(Modifier.safeDrawingPadding().widthIn(max = Spacing.readingColumn).fillMaxSize()
            .align(Alignment.TopCenter).padding(horizontal = Spacing.l)) {
            val large = isLargeText()
            val short = maxHeight < 560.dp || large
            val landscape = maxWidth >= 540.dp && maxHeight < 500.dp && !large
            // One title throughout the fade. Keep the phrase centred once the controls leave.
            val enter = fadeIn(motionSpec()) + expandVertically(motionSpec(), expandFrom = Alignment.Bottom)
            val exit = fadeOut(motionSpec(Motion.SLOW_MILLIS)) + shrinkVertically(motionSpec(Motion.TRAVEL_MILLIS), shrinkTowards = Alignment.Bottom)
            // The waveform stays when the controls rest; the rest fades with them.
            val controls: @Composable ColumnScope.() -> Unit = {
                AnimatedVisibility(!quiet && cues != null, enter = enter, exit = exit) {
                    QuranText(fit, type.caption, color = Dusk.quiet, textAlign = TextAlign.Center)
                }
                ListeningTrack(voice, playback, position, length, ready, onSeek) { drag = it }
                AnimatedVisibility(!quiet, enter = enter, exit = exit) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ListeningControls(voice, player, playback, position, length, ready, cues, onToggle, onSeek)
                        Box(Modifier.padding(vertical = Spacing.m)) { action() }
                    }
                }
            }
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().heightIn(min = Spacing.controlHeight), verticalAlignment = Alignment.CenterVertically) {
                    val closeLabel = when {
                        choosing -> PrayerAdhanPlayerText.closeBackgrounds
                        browsing -> PrayerAdhanPlayerText.closePhrases
                        else -> PrayerAdhanPlayerText.backToVoices
                    }
                    AnimatedVisibility(!quiet, enter = fadeIn(motionSpec()), exit = fadeOut(motionSpec(Motion.SLOW_MILLIS))) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SymbolButton(closeLabel, { if (panel) back() else onCollapse() }, Modifier.size(Spacing.touchTarget)) {
                                LucideIcon(if (panel) LucideIcons.ChevronLeft else LucideIcons.ChevronDown, Dusk.ink, size = IconSize.large)
                            }
                            // The player itself needs no title: the arrow says it closes and the adhan's words say what plays (owner, 2026-12-17).
                            // A panel is another page, so it names itself.
                            if (panel && !options) Column(Modifier.weight(1f).padding(vertical = Spacing.s)) {
                                QuranText(if (choosing) PrayerAdhanPlayerText.backgrounds else PrayerAdhanPlayerText.phrases, type.entry, Modifier.semantics { heading() }, color = Dusk.ink)
                            }
                        }
                    }
                }
                if (choosing) BackgroundPicker(downloads, call.look, call.home, sky, checkNotNull(call.changeLook)) { choosing = false }
                else if (browsing && cues != null && ready) PhraseList(cues, index) { ms -> onSeek(ms); browsing = false }
                else {
                    val title: @Composable (Boolean) -> Unit = { scrolls ->
                        ListeningTitle(voice.name, fit, cues, position, call.look.showMeaning, scrolls, minimal = quiet)
                    }
                    if (landscape) {
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) { title(true) }
                            Column(Modifier.weight(1.1f).verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally) { controls() }
                        }
                    } else {
                        val scroll = short && !quiet
                        val body = if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier.fillMaxSize()
                        Column(body, horizontalAlignment = Alignment.CenterHorizontally) {
                            val room = if (scroll) Modifier.padding(vertical = Spacing.xl) else Modifier.weight(1f)
                            Box(room.fillMaxWidth(), contentAlignment = BiasAlignment(0f, if (quiet) -.18f else -.21f)) { title(!scroll) }
                            controls()
                        }
                    }
                }
            }
            // The first tap belongs to reveal, even if a transport button appears under the finger.
            if (quiet || options) Box(Modifier.fillMaxSize().semantics {
                contentDescription = if (quiet) PrayerAdhanPlayerText.showControls else PrayerAdhanPlayerText.closeOptions
            }.clickable(role = Role.Button) {
                controlsState.reveal()
                options = false
            })
            if (!panel) PlayerOptions(options, { options = !options; controlsState.reveal() },
                backgrounds = if (call.changeLook != null) ({ options = false; choosing = true }) else null,
                phrases = if (cues != null && ready) ({ options = false; browsing = true }) else null,
                saved = favourite, saveLabel = if (favourite) PrayerCallPageText.unsave(voice.name) else PrayerCallPageText.saveVoice(voice.name),
                onSave = { onFavourite(); options = false },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = Spacing.s))
        }
    }
}
