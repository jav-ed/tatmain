package com.example.quran.adhan

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.example.quran.core.prayer.adhan.AdhanVolume

/** A transient exclusive turn: competing recitation pauses through normal focus handling and is never restarted by us. */
internal class AdhanFocus(context: Context, volume: AdhanVolume, onLost: () -> Unit) {
    val attributes: AudioAttributes = AudioAttributes.Builder().setUsage(if (volume == AdhanVolume.Alarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val manager = context.getSystemService(AudioManager::class.java)
    private val listener = AudioManager.OnAudioFocusChangeListener { change -> if (change < 0) onLost() }
    private val request = if (Build.VERSION.SDK_INT >= 26) AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(attributes).setAcceptsDelayedFocusGain(false).setOnAudioFocusChangeListener(listener, Handler(Looper.getMainLooper())).build() else null

    @Suppress("DEPRECATION")
    fun acquire(): Boolean {
        // A telephone/communication session has priority, even if an alarm stream could otherwise obtain focus.
        if (manager.mode != AudioManager.MODE_NORMAL) return false
        return (if (Build.VERSION.SDK_INT >= 26) manager.requestAudioFocus(checkNotNull(request))
            else manager.requestAudioFocus(listener, if (attributes.usage == AudioAttributes.USAGE_ALARM) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    @Suppress("DEPRECATION")
    fun release() {
        if (Build.VERSION.SDK_INT >= 26) manager.abandonAudioFocusRequest(checkNotNull(request)) else manager.abandonAudioFocus(listener)
    }
}
