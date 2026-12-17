package com.example.quran.entries.prayer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.example.quran.core.design.components.controls.SymbolButton
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.feature.prayer.adhan.AdhanWords
import com.example.quran.feature.prayer.adhan.player.Dusk
import com.example.quran.feature.prayer.adhan.player.controls.PlayerDock
import com.example.quran.feature.prayer.adhan.player.controls.rememberPlayerVisibility
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.adhan.look.AdhanEffect
import com.example.quran.core.prayer.adhan.recordingId
import com.example.quran.core.prayer.adhan.words.AdhanText
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.scene.drawing.LocalCallShare
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.entries.ScreenWiring
import com.example.quran.entries.home.rememberHomeMoment
import com.example.quran.feature.prayer.adhan.AdhanScreen
import com.example.quran.feature.prayer.adhan.AdhanShown
import com.example.quran.feature.prayer.adhan.player.AdhanScene
import com.example.quran.feature.prayer.adhan.player.AdhanStage

/** Observe local playback only. Replay is explicit and never changes the scheduled calls. */
@Composable
internal fun AdhanEntry(prayer: Prayer?, wiring: ScreenWiring, onClose: () -> Unit) {
    val prayers = wiring.prayer
    val audio = requireNotNull(prayers.call?.audio) { "The adhan screen was opened on a device that cannot play a call to prayer" }
    val playback by audio.state.collectAsState()
    // A one-shot test has no prayer or local time, and works before location setup.
    val timeText = if (prayer == null) null else {
        val now by rememberNowSeconds(wiring.calendar.clock)
        val outlook = remember(prayers.settings, prayers.calendar, now / MINUTE) { prayerOutlook(prayers.settings, prayers.clock, now, prayers.calendar) }
        check(outlook is PrayerOutlook.Ready) { "The adhan screen of $prayer was opened while the prayer times are not ready: $outlook" }
        TimeText.clockText(outlook.timeOf(prayer).secondOfDay, use24Hours = prayers.settings.clock == ClockStyle.Hours24)
    }
    val moment = rememberHomeMoment(prayers, wiring.calendar)
    val look = wiring.adhanLook.look
    val finished = (playback as? AdhanPlayback.Finished)?.takeIf { it.notice.prayer == prayer }
    val calling = finished == null && (if (prayer == null) playback.testing else playback.activePrayer == prayer)
    // The test route follows the service. A real prayer replacing a sample owns its own controls.
    if (prayer == null && !calling && finished == null) return
    val recordingId = finished?.notice?.voiceId ?: playback.recordingId.takeIf { calling }
    val center = wiring.state.downloads
    val voice by key(recordingId) { produceState<AdhanVoice?>(null) { value = recordingId?.let { AdhanVoices.byId(it) } } }
    val shown by key(voice, center) {
        produceState<AdhanShown?>(null) {
            val recording = voice ?: return@produceState
            val timeline = ListeningTimeline.load(recording, center?.timingSource)
            value = if (timeline != null) AdhanShown.Timed(timeline)
            else AdhanShown.untimed(AdhanText.load(wiring.platform.oursDrafts), prayer, recording.supports(Prayer.FAJR))
        }
    }
    val share = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(audio.progress) {
        audio.progress.collect { place -> share.floatValue = place?.let { it.positionMs.toFloat() / it.lengthMs } ?: 0f }
    }
    var options by remember { mutableStateOf(false) }
    var moving by rememberSaveable { mutableStateOf(look.animatePresets) }
    var meaning by rememberSaveable { mutableStateOf(look.showMeaning) }
    val controls = key(finished) { rememberPlayerVisibility(!calling || options, startQuiet = calling) }
    val quiet = controls.quiet && calling
    fun close() {
        val live = audio.state.value
        if (live === finished || (calling && if (prayer == null) live.testing else live.activePrayer == prayer)) audio.stop()
        onClose()
    }
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = options,
        onBackCompleted = { options = false })
    val withFlag = center?.backgrounds?.selection?.collectAsState()?.value?.startsWith("background:aqsa") == true
    val scene = AdhanScene(center, look.copy(animatePresets = moving), wiring.home.settings, moment.sky)
    CompositionLocalProvider(LocalCallShare provides share.takeIf { calling && AdhanEffect.LightsAnswer in look.effects }) {
        AdhanStage(scene, quiet, running = calling, modifier = controls.observe) {
            val progress by audio.progress.collectAsState()
            AdhanScreen(prayer, timeText, shown, meaning, look.effects, calling,
                voice = voice, position = finished?.positionMs ?: progress?.positionMs ?: 0,
                onStop = ::close, quiet = quiet, withFlag = withFlag, onReplay = finished?.let { done ->
                    { options = false; audio.replay(done) }
                })
            // Keep the hidden Stop available to screen readers without a visible transport bar.
            if (quiet || options) Box(Modifier.fillMaxSize().semantics {
                contentDescription = if (quiet) "Show controls" else "Close options"
                if (calling) customActions = listOf(CustomAccessibilityAction(AdhanWords.STOP) { close(); true })
            }.clickable(role = Role.Button) { controls.reveal(); options = false })
            PlayerDock(options, quiet, { options = !options; controls.reveal() },
                Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(top = Spacing.s, end = Spacing.l)) {
                SymbolButton(if (meaning) "Hide meaning" else "Show meaning", { meaning = !meaning },
                    Modifier.size(Spacing.touchTarget)) {
                    LucideIcon(LucideIcons.Languages, if (meaning) Dusk.gold else Dusk.ink, size = IconSize.action)
                }
                SymbolButton(if (moving) "Still landscape" else "Animate landscape", { moving = !moving },
                    Modifier.size(Spacing.touchTarget)) {
                    LucideIcon(LucideIcons.Image, if (moving) Dusk.gold else Dusk.ink, size = IconSize.action)
                }
            }
        }
    }
}

private const val MINUTE = 60L
