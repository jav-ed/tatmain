package com.example.quran.adhan

import android.content.Context
import android.content.Intent
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.prayer.adhan.AdhanPlayback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * While an adhan sounds it owns the headphone buttons. Without a session of its own, Android sent a press to the recitation's session: the
 * paused surah started again, took the audio focus and the adhan stopped (seen on the phone, 2026-12-19). Android gives a press to the session
 * whose state matches the app's playing sound, so this session says "playing" exactly while the adhan plays and is released with it.
 *
 * A call at prayer time sounds at alarm volume, and Android leaves alarm sound out when it picks the session for a press: it went to the
 * paused recitation again. So the recitation's session hands every press to [takeOver] while an adhan sounds. A press can still reach
 * another app whose music played last; that app may then take the sound and end the adhan, as any app could.
 *
 * A call at prayer time stops on a press, like the Stop of its notice. A preview pauses and resumes, like its own button. Next, previous and
 * the rest are swallowed: there is nothing to skip to, and they must not wake the recitation either.
 */
internal class AdhanButtons(context: Context, private val preview: Boolean, private val stop: () -> Unit, private val control: (Intent) -> Unit) {
    private val session = MediaSession(context, PrayerCallPageText.adhan)
    private var job: Job? = null
    private var released = false

    init {
        session.setCallback(object : MediaSession.Callback() {
            override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean = take(mediaButtonIntent)
        })
    }

    /** Mirrors the adhan's state into the session until [close]; the session starts active and playing, since the sound has just begun. */
    fun open(scope: CoroutineScope) {
        session.isActive = true
        sounding = this
        job = scope.launch {
            AdhanStatus.state.collect { state ->
                if (released) return@collect
                val playing = state is AdhanPlayback.Playing
                session.setPlaybackState(PlaybackState.Builder()
                    .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, PlaybackState.PLAYBACK_POSITION_UNKNOWN, if (playing) 1f else 0f)
                    .setActions(PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_STOP).build())
            }
        }
    }

    private fun press(code: Int) {
        when (code) {
            KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY, KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                if (!preview) return stopByPress()
                val playing = AdhanStatus.state.value is AdhanPlayback.Playing
                // A press on Play while playing, or on Pause while paused, changes nothing, as on the preview's own button.
                if (code == KeyEvent.KEYCODE_MEDIA_PLAY && playing || code == KeyEvent.KEYCODE_MEDIA_PAUSE && !playing) return
                control(Intent(if (playing) "pause" else "resume"))
            }
            KeyEvent.KEYCODE_MEDIA_STOP -> stopByPress()
        }
    }

    // A double press is two presses 20 ms apart (seen on the phone, 2026-12-19): the first ended the adhan, the second started the recitation.
    // So the presses of the next second still belong to the adhan that just ended.
    private fun stopByPress() {
        quietUntil = SystemClock.uptimeMillis() + AFTER_STOP_MS
        stop()
    }

    private fun take(intent: Intent): Boolean {
        val key = keyOf(intent)
        // Only the first down of a press acts; its up and the repeats of a held button are swallowed with it.
        if (key.action == KeyEvent.ACTION_DOWN && key.repeatCount == 0) press(key.keyCode)
        return true
    }

    fun close() {
        if (sounding === this) sounding = null
        released = true
        job?.cancel()
        session.isActive = false
        session.release()
    }

    companion object {
        // Set and read on the main thread only: the adhan service and the recitation's session both run their callbacks there.
        private var sounding: AdhanButtons? = null
        private var quietUntil = 0L
        private const val AFTER_STOP_MS = 1_000L

        /** The recitation's session calls this first with every media button: true when an adhan sounds, or just ended by a press, and took it. */
        fun takeOver(intent: Intent): Boolean = sounding?.take(intent) ?: (SystemClock.uptimeMillis() < quietUntil)
    }

    private fun keyOf(intent: Intent): KeyEvent = checkNotNull(
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT),
    ) { "A media button reached the adhan without its key event: $intent" }
}
