package com.example.quran.entries.prayer

import androidx.compose.runtime.*
import com.example.quran.feature.prayer.adhan.player.ScheduledPlayer
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.prayer.adhan.AdhanVoice
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.adhan.recordingId
import com.example.quran.core.prayer.adhan.words.ours.AdhanText
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.entries.ScreenWiring
import com.example.quran.entries.home.rememberHomeMoment
import com.example.quran.feature.prayer.adhan.AdhanShown
import com.example.quran.feature.prayer.adhan.player.AdhanScene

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
    fun close() {
        val live = audio.state.value
        if (live === finished || (calling && if (prayer == null) live.testing else live.activePrayer == prayer)) audio.stop()
        onClose()
    }
    val progress = audio.progress.collectAsState()
    ScheduledPlayer(AdhanScene(center, look, wiring.home.settings, moment.sky), prayer, timeText, voice, shown, calling,
        position = { finished?.positionMs ?: progress.value?.positionMs ?: 0 }, stop = ::close,
        replay = finished?.let { done -> { audio.replay(done) } })
}

private const val MINUTE = 60L
