package com.example.quran.audio.loudness

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Timeline
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.quran.core.audio.engine.AudioItem
import com.example.quran.core.audio.loudness.Leveler
import com.example.quran.core.audio.loudness.LoudnessMeter
import com.example.quran.core.audio.loudness.VoiceLoudness
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Brings each voice to the one loudness while it plays (see [VoiceLoudness]), and measures a voice that is not known yet. At every border between two recordings ExoPlayer lets the last one run out and says
 * which one comes ([onFlush]), so the gain changes exactly there. Runs on the thread of the sound.
 */
@OptIn(UnstableApi::class)
class LevelingProcessor(private val loudness: VoiceLoudness) : BaseAudioProcessor() {
    private var voice: String? = null
    private var leveler: Leveler? = null
    private var meter: LoudnessMeter? = null
    private val meters = mutableMapOf<String, LoudnessMeter>() // a voice may be heard in many short pieces, one ayah each
    private var samples = FloatArray(0)
    private var ready = ShortArray(0)
    private var readyCount = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount !in 1..2) throw UnhandledAudioFormatException("Only 16 bit sound with one or two channels can be leveled", inputAudioFormat)
        return inputAudioFormat
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        readyCount = 0
        val rate = inputAudioFormat.sampleRate
        val channels = inputAudioFormat.channelCount
        val speaks = streamMetadata.voice()
        voice = speaks
        if (speaks == null || rate <= 0) {
            leveler = null
            meter = null
            return
        }
        leveler = loudness.gainOf(speaks).takeIf { it != 0.0 }?.let { Leveler(rate, channels, it) }
        meter = if (loudness.isKnown(speaks)) null else meters.getOrPut("$speaks $rate $channels") { LoudnessMeter(rate, channels) }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val count = inputBuffer.remaining() / 2
        if (count == 0) return
        checkNotNull(voice) { "Sound arrived before the player said whose recording it is, so its loudness cannot be set" }
        val frames = count / inputAudioFormat.channelCount
        if (samples.size < count) samples = FloatArray(count)
        val input = inputBuffer.asShortBuffer()
        for (index in 0 until count) samples[index] = input[index] / FULL_SCALE
        meter?.let { measure(it, frames) }
        val leveler = leveler
        if (leveler == null) {
            replaceOutputBuffer(count * 2).put(inputBuffer).flip()
            return
        }
        inputBuffer.position(inputBuffer.limit())
        leveler.add(samples, frames, ::take)
        giveReady()
    }

    // The leveler still holds the last milliseconds. They wait in [ready] until the player has taken what came before them, see [getOutput].
    override fun onQueueEndOfStream() {
        leveler?.finish(::take)
        leveler = null
    }

    override fun getOutput(): ByteBuffer {
        if (super.isEnded()) giveReady()
        return super.getOutput()
    }

    override fun isEnded(): Boolean = super.isEnded() && readyCount == 0

    override fun onReset() {
        voice = null
        leveler = null
        meter = null
        meters.clear()
        readyCount = 0
    }

    private fun measure(meter: LoudnessMeter, frames: Int) {
        meter.add(samples, frames)
        if (meter.seconds < VoiceLoudness.LEARNING_SECONDS) return
        meter.loudness()?.let { loudness.learn(checkNotNull(voice), it) }
        this.meter = null
        meters.clear()
    }

    private fun take(piece: FloatArray, frames: Int) {
        val count = frames * inputAudioFormat.channelCount
        if (ready.size < readyCount + count) ready = ready.copyOf(maxOf(ready.size * 2, readyCount + count))
        for (index in 0 until count) ready[readyCount++] = (piece[index] * FULL_SCALE).roundToInt().coerceIn(-32768, 32767).toShort()
    }

    private fun giveReady() {
        if (readyCount == 0) return
        val out = replaceOutputBuffer(readyCount * 2)
        for (index in 0 until readyCount) out.putShort(ready[index])
        out.flip()
        readyCount = 0
    }

    // The queue of the engine carries its own item with every recording. Before the first recording there is none.
    private fun AudioProcessor.StreamMetadata.voice(): String? {
        val uid = periodUid ?: return null
        if (timeline.isEmpty) return null
        val window = timeline.getWindow(timeline.getPeriodByUid(uid, Timeline.Period()).windowIndex, Timeline.Window())
        return checkNotNull(window.mediaItem.localConfiguration?.tag as? AudioItem) { "Audio media ${window.mediaItem.mediaId} does not say whose voice it is" }.voice
    }

    private companion object {
        const val FULL_SCALE = 32768f
    }
}
