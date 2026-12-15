package com.example.quran.core.prayer.adhan

import com.example.quran.core.prayer.model.Prayer
import kotlinx.coroutines.flow.StateFlow

enum class AdhanVolume(val label: String) { Alarm("Alarm volume"), Media("Media volume") }

sealed interface AdhanPlayback {
    /** Only an active scheduled call has a prayer. Never infer it from the time or the chosen recording. */
    val activePrayer: Prayer? get() = null
    data object Idle : AdhanPlayback
    data class Loading(val voiceId: String, override val activePrayer: Prayer? = null) : AdhanPlayback
    data class Playing(val voiceId: String, override val activePrayer: Prayer? = null) : AdhanPlayback
    /** A preview the reader stopped for a moment: it keeps its place and goes on from it. A call at prayer time is never paused. */
    data class Paused(val voiceId: String) : AdhanPlayback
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

    fun preview(voiceId: String)

    /** Previews only; the recording keeps its place. */
    fun pause()

    fun resume()

    /** Previews only; [positionMs] counts from the reviewed opening and is held between its start and its end. */
    fun seekTo(positionMs: Int)

    fun stop()
    fun stopPreview()
}

val AdhanPlayback.isPreview: Boolean get() = when (this) {
    is AdhanPlayback.Loading, is AdhanPlayback.Playing -> activePrayer == null
    is AdhanPlayback.Paused -> true
    else -> false
}

/** The phone is sounding a call at its time, or getting ready to: not a preview of the reader's, so it is never paused and its one control is Stop. */
val AdhanPlayback.isCall: Boolean get() = activePrayer != null

/** The voice a state is about, or null while nothing plays. */
val AdhanPlayback.recordingId: String? get() = when (this) {
    AdhanPlayback.Idle -> null
    is AdhanPlayback.Loading -> voiceId
    is AdhanPlayback.Playing -> voiceId
    is AdhanPlayback.Paused -> voiceId
    is AdhanPlayback.Failed -> voiceId
}
