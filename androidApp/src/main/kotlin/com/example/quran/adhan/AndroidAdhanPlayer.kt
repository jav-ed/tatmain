package com.example.quran.adhan

import com.example.quran.core.language.words.PrayerCallNoticesText
import com.example.quran.core.prayer.adhan.PreviewOptions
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
    val options = MutableStateFlow(PreviewOptions())
    var generation = android.os.SystemClock.elapsedRealtimeNanos()
    var foreground = false
    var hidden: Long? = null
}

class AndroidAdhanPlayer(context: Context) : AdhanPlayer {
    private val context = context.applicationContext
    override val state = AdhanStatus.state
    override val progress = AdhanStatus.progress

    override val options = AdhanStatus.options

    override fun configurePreview(options: PreviewOptions) {
        val now = state.value
        check((now is AdhanPlayback.Playing && now.isPreview) || now is AdhanPlayback.Paused) {
            "Only a playing or paused preview accepts listening controls, got $now"
        }
        options.checkedFor(checkNotNull(progress.value) { "Preview has no duration" }.lengthMs)
        send("options") {
            putExtra("rate", options.rate.name)
            options.loop?.let { putExtra("from", it.startMs); putExtra("until", it.endMs) }
        }
    }

    override fun preview(voiceId: String) {
        val notice = CallNotice("preview", System.currentTimeMillis() / 1000, PrayerCallNoticesText.preview, PrayerCallNoticesText.previewLine, false, voiceId, AdhanVolume.Media)
        AdhanPlaybackService.begin(context, notice, preview = true)
    }

    override fun replay(finished: AdhanPlayback.Finished) {
        // Never enqueue a second alarm or replace a new call with a stale tap.
        if (state.value !== finished) return
        AdhanPlaybackService.begin(context, finished.notice.copy(utcSeconds = System.currentTimeMillis() / 1000))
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
