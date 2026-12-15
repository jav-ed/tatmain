package com.example.quran.entries.prayer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import com.example.quran.core.dua.ours.Drafts
import com.example.quran.core.scene.drawing.LocalCallShare
import com.example.quran.core.scene.drawing.LocalDrawings
import com.example.quran.core.prayer.adhan.look.AdhanEffect
import com.example.quran.core.prayer.adhan.AdhanProgress
import com.example.quran.core.prayer.adhan.AdhanVoices
import com.example.quran.core.prayer.adhan.recordingId
import com.example.quran.core.prayer.adhan.words.AdhanPhrase
import com.example.quran.core.prayer.adhan.words.AdhanText
import com.example.quran.feature.prayer.adhan.AdhanLine
import com.example.quran.feature.prayer.adhan.AdhanShown
import kotlinx.coroutines.flow.StateFlow
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.schedule.PrayerOutlook
import com.example.quran.core.prayer.schedule.prayerOutlook
import com.example.quran.core.prayer.ClockStyle
import com.example.quran.core.time.TimeText
import com.example.quran.core.time.rememberNowSeconds
import com.example.quran.entries.ScreenWiring
import com.example.quran.entries.home.rememberHomeMoment
import com.example.quran.feature.prayer.adhan.AdhanScreen

/**
 * The adhan screen of [prayer], wired from the app: it stands on the reader's own drawn scene of the home, in the sky of this moment (the call sounds at the time of the prayer, so the sky is
 * that of the prayer: the glow after sunset at Maghrib, the night at Isha), with the ink the home would choose for it. In the middle the words of the adhan (Docs/Azan/Adhan/Words): the phrase being called where the voice has
 * phrase times, else every phrase once as a quiet list. [onClose] leaves the screen; Stop also stops the call.
 */
@Composable
internal fun AdhanEntry(prayer: Prayer, wiring: ScreenWiring, onClose: () -> Unit) {
    val prayers = wiring.prayer
    val audio = requireNotNull(prayers.call?.audio) { "The adhan screen was opened on a device that cannot play a call to prayer" }
    val playback by audio.state.collectAsState()
    val now by rememberNowSeconds(wiring.calendar.clock)
    val outlook = remember(prayers.settings, prayers.calendar, now / MINUTE) { prayerOutlook(prayers.settings, prayers.clock, now, prayers.calendar) }
    // A call sounds only where the times are known, so a screen without them was opened by a mistake and says what was asked.
    check(outlook is PrayerOutlook.Ready) { "The adhan screen of $prayer was opened while the prayer times are not ready: $outlook" }
    val timeText = TimeText.clockText(outlook.timeOf(prayer).secondOfDay, use24Hours = prayers.settings.clock == ClockStyle.Hours24)
    val moment = rememberHomeMoment(prayers, wiring.calendar)
    val look = wiring.adhanLook.look
    val scenery = adhanScenery(look.sceneOf(wiring.home.settings, ready = LocalDrawings.current.keys), moment.sky.moment, moment.sky.moon)
    val calling = playback.activePrayer == prayer
    val recordingId = playback.recordingId.takeIf { calling }
    val recording by produceState<String?>(null, recordingId) {
        value = recordingId?.let { AdhanVoices.byId(it).name }
    }
    // How far the call has gone, for a drawn place that answers it: set as the player moves and read only by the drawing.
    val share = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(audio.progress) { audio.progress.collect { place -> share.floatValue = place?.let { it.positionMs.toFloat() / it.lengthMs } ?: 0f } }
    CompositionLocalProvider(LocalCallShare provides share.takeIf { calling && AdhanEffect.LightsAnswer in look.effects }) { AdhanScreen(
        prayer = prayer,
        timeText = timeText,
        shown = shownWords(prayer, recordingId, wiring.platform.oursDrafts, audio.progress),
        showMeaning = look.showMeaning,
        effects = look.effects,
        calling = calling,
        recording = recording,
        scenery = scenery,
        onStop = {
            if (calling && audio.state.value.activePrayer == prayer) audio.stop()
            onClose()
        },
    ) }
}

/**
 * What the middle shows: the phrase at the player's place when the voice that sounds has phrase times (counted from the start of its file, so its reviewed opening is added to the player's place),
 * otherwise every phrase once, in the order of the adhan (the phrase of Fajr only at Fajr). Null until the words are read, or where this build holds no phrase it may show.
 */
@Composable
private fun shownWords(prayer: Prayer, voiceId: String?, drafts: Drafts, progress: StateFlow<AdhanProgress?>): AdhanShown? {
    val text by produceState<AdhanText?>(null, drafts) { value = AdhanText.load(drafts) }
    val opening by produceState<Int?>(null, voiceId) { value = voiceId?.let { AdhanVoices.byId(it).startMs } }
    // The place moves four times a second, and only this small part reads it.
    val place by progress.collectAsState()
    val loaded = text ?: return null
    val words = loaded.words.phrases.filter { it.id != FAJR_PHRASE || prayer == Prayer.FAJR }
    if (words.isEmpty()) return null
    val times = voiceId?.let { loaded.times[it] }
    val start = opening
    if (times == null || start == null) return AdhanShown.Whole(words.map { it.line() })
    val at = times.indexAt((place?.positionMs ?: 0) + start)
    fun lineAt(index: Int) = times.phrases.getOrNull(index)?.let { loaded.words.of(it.id).line() }
    return AdhanShown.Calling(lineAt(at - 1), checkNotNull(lineAt(at)), lineAt(at + 1))
}

internal fun AdhanPhrase.line() = AdhanLine(arabic, transliteration, meaning)

// The phrase that only the adhan of Fajr has.
private const val FAJR_PHRASE = "salatu-khayr"

private const val MINUTE = 60L
