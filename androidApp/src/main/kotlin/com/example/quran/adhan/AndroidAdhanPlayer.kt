package com.example.quran.adhan

import android.content.Context
import android.content.Intent
import com.example.quran.core.prayer.adhan.AdhanPlayback
import com.example.quran.core.prayer.adhan.AdhanPlayer
import com.example.quran.core.prayer.adhan.AdhanProgress
import com.example.quran.core.prayer.adhan.AdhanVolume
import com.example.quran.core.prayer.adhan.isPreview
import com.example.quran.core.prayer.call.CallNotice
import kotlinx.coroutines.flow.MutableStateFlow

/** Shared by the service and activity in this process; the foreground service owns playback across activity recreation. */
internal object AdhanStatus {
    val state = MutableStateFlow<AdhanPlayback>(AdhanPlayback.Idle)
    val progress = MutableStateFlow<AdhanProgress?>(null)
    var generation = 0L
}

class AndroidAdhanPlayer(context: Context) : AdhanPlayer {
    private val context = context.applicationContext
    override val state = AdhanStatus.state
    override val progress = AdhanStatus.progress

    override fun preview(voiceId: String) {
        val notice = CallNotice("preview", System.currentTimeMillis() / 1000, "Adhan preview", "Tap Stop to end the preview", false, voiceId, AdhanVolume.Media)
        AdhanPlaybackService.begin(context, notice, preview = true)
    }

    override fun pause() {
        val now = state.value
        check(now is AdhanPlayback.Playing && now.isPreview) { "Only a preview that plays can be paused, the player is $now" }
        send("pause")
    }

    override fun resume() {
        check(state.value is AdhanPlayback.Paused) { "Only a paused preview can go on, the player is ${state.value}" }
        send("resume")
    }

    override fun seekTo(positionMs: Int) {
        val now = state.value
        check((now is AdhanPlayback.Playing && now.isPreview) || now is AdhanPlayback.Paused) { "Only a preview that plays or waits can be moved, the player is $now" }
        send("seek") { putExtra("position", positionMs) }
    }

    // The service that plays takes these from the open screen. A command carries the token of the recording it is meant for, so a late press cannot move the next one.
    private fun send(action: String, extras: Intent.() -> Unit = {}) {
        context.startService(Intent(context, AdhanPlaybackService::class.java).setAction(action).putExtra("token", AdhanStatus.generation).apply(extras))
    }

    override fun stop() {
        AdhanStatus.generation++
        context.stopService(Intent(context, AdhanPlaybackService::class.java))
        state.value = AdhanPlayback.Idle
        AdhanStatus.progress.value = null
    }
    override fun stopPreview() { if (state.value.isPreview) stop() }
}
