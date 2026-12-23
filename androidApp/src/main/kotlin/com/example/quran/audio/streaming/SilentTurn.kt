package com.example.quran.audio.streaming

import android.util.Base64
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import com.example.quran.core.audio.engine.AudioItem
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The recording is not at its source as the app knows it: taken away, or another file in its place. Trying again soon does not help, unlike without internet. */
internal class NotAtSource(diagnostic: String) : java.io.IOException(diagnostic, StreamFailure("This recording is not at its source any more.", diagnostic))

internal fun Throwable.isNotAtSource(): Boolean = generateSequence(this) { it.cause }.any { it is NotAtSource }

/**
 * A moment of silence in the place of a [missing] item. The queue keeps its length and its order, so every ayah stays where the controller knows it, and the recitation before it is heard to its end:
 * an item that fails would stop the player, and with it the last moment of what still sounds.
 */
internal fun silentTurn(missing: AudioItem): MediaItem = MediaItem.Builder().setMediaId("silence:${missing.file}").setUri(SILENCE).setMimeType(MimeTypes.AUDIO_WAV)
    .setTag(missing.copy(clip = null, stream = null, repeatableAyah = false)).build()

private const val RATE = 8_000
private const val HEADER = 44

// A tenth of a second in 16 bit, as a WAV inside its own address, so nothing is shipped or fetched for it.
private val SILENCE: String by lazy {
    val sound = RATE / 10 * 2
    val wav = ByteBuffer.allocate(HEADER + sound).order(ByteOrder.LITTLE_ENDIAN)
    wav.put("RIFF".toByteArray()).putInt(HEADER - 8 + sound).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
        .put("data".toByteArray()).putInt(sound)
    "data:audio/wav;base64," + Base64.encodeToString(wav.array(), Base64.NO_WRAP)
}
