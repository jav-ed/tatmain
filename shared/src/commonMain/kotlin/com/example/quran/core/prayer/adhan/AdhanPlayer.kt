package com.example.quran.core.prayer.adhan

import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.prayer.model.Prayer
import com.example.quran.core.prayer.call.CallNotice
import kotlinx.coroutines.flow.StateFlow

enum class AdhanVolume(private val labelWords: () -> String) { Alarm({ PrayerCallPageText.alarmVolume }), Media({ PrayerCallPageText.mediaVolume });

    val label: String get() = labelWords()
}

sealed interface AdhanPlayback {
    /** Only an active scheduled call has a prayer. Never infer it from the time or the chosen recording. */
    val activePrayer: Prayer? get() = null
    // A one-shot sound check has Stop but must never present itself as a prayer.
    val testing: Boolean get() = false
    data object Idle : AdhanPlayback
    data class Loading(val voiceId: String, override val activePrayer: Prayer? = null, override val testing: Boolean = false) : AdhanPlayback
    data class Playing(val voiceId: String, override val activePrayer: Prayer? = null, override val testing: Boolean = false) : AdhanPlayback
    /** A preview the reader stopped for a moment: it keeps its place and goes on from it. A call at prayer time is never paused. */
    data class Paused(val voiceId: String) : AdhanPlayback
    // A replay belongs to this completed session only. Stop, focus loss and previews never create one.
    class Finished(val notice: CallNotice, val positionMs: Int) : AdhanPlayback {
        init {
            require(notice.voiceId != null && (notice.isTest || notice.prayer != null) && positionMs >= 0) {
                "Invalid completed adhan ${notice.id} at ${positionMs}ms"
            }
        }
        override val testing get() = notice.isTest
    }
    data class Failed(val voiceId: String, val reason: String) : AdhanPlayback
}

/** Where the recording is, counted from its reviewed opening: what the reader hears runs from 0 to [lengthMs]. */
data class AdhanProgress(val positionMs: Int, val lengthMs: Int) {
    init {
        require(lengthMs > 0 && positionMs in 0..lengthMs) { "Adhan position ${positionMs}ms is outside its length ${lengthMs}ms" }
    }
}

/** One preview or scheduled call at a time. Platforms own their foreground lifetime, file validation and audio focus. */
interface AdhanPlayer {
    val state: StateFlow<AdhanPlayback>

    /** Where the recording that plays or waits is, or null when none does. A flow of its own: a bar that moves four times a second redraws only what shows it, not whoever watches [state]. */
    val progress: StateFlow<AdhanProgress?>

    val options: StateFlow<PreviewOptions>
    fun configurePreview(options: PreviewOptions)

    fun preview(voiceId: String)
    fun replay(finished: AdhanPlayback.Finished)

    /** Previews only; the recording keeps its place. */
    fun pause()

    fun resume()

    /** Previews only; [positionMs] counts from the reviewed opening and is held between its start and its end. */
    fun seekTo(positionMs: Int)

    fun stop()
    fun stopPreview()
}

val AdhanPlayback.isPreview: Boolean get() = when (this) {
    is AdhanPlayback.Loading, is AdhanPlayback.Playing -> !isCall
    is AdhanPlayback.Paused -> true
    else -> false
}

/** The phone is sounding a call at its time, or getting ready to: not a preview of the reader's, so it is never paused and its one control is Stop. */
val AdhanPlayback.isCall: Boolean get() = this !is AdhanPlayback.Finished && (activePrayer != null || testing)

/** The voice a state is about, or null while nothing plays. */
val AdhanPlayback.recordingId: String? get() = when (this) {
    AdhanPlayback.Idle, is AdhanPlayback.Finished -> null
    is AdhanPlayback.Loading -> voiceId
    is AdhanPlayback.Playing -> voiceId
    is AdhanPlayback.Paused -> voiceId
    is AdhanPlayback.Failed -> voiceId
}
