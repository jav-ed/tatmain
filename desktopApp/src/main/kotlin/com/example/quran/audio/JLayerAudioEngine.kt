package com.example.quran.audio

import com.example.quran.core.audio.engine.AudioEngine
import com.example.quran.core.audio.engine.AudioItem
import javazoom.jl.decoder.Bitstream
import javazoom.jl.decoder.Decoder
import javazoom.jl.decoder.SampleBuffer
import java.io.BufferedInputStream
import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.FloatControl
import javax.sound.sampled.SourceDataLine
import kotlin.concurrent.thread
import kotlin.math.ceil
import kotlin.math.log10

/**
 * Plays unchanged mp3 files on the desktop: JLayer decodes frames and a Java Sound line plays them. A development
 * tool needs no more than this, so pause and skip are polled between frames (about 26 ms). Gapless transitions are
 * not a goal here; the phone engines are the product. A bounded item writes only the PCM samples within its clip.
 *
 * A replaced or stopped list is noticed through [generation]. A start or seek reads past the earlier MP3 frames,
 * which is fast because JLayer cannot jump. Its first decoded frames may sound rough, a development-tool limitation.
 */
class JLayerAudioEngine : AudioEngine {
    override var listener: AudioEngine.Listener? = null

    @Volatile private var generation = 0
    @Volatile private var paused = false
    @Volatile private var skipRequest = NO_SKIP
    @Volatile private var seekRequest = NO_SEEK
    @Volatile private var duration: Long? = null
    @Volatile private var position = 0L
    @Volatile private var repeatTimes = 1
    @Volatile private var volumeLevel = 1f
    @Volatile private var activeLine: SourceDataLine? = null
    @Volatile private var queue: List<AudioItem> = emptyList()
    @Volatile private var currentItem: AudioItem? = null

    override fun repeatEach(times: Int) {
        require(times > 0) { "Audio repeat count must be positive, got $times" }
        repeatTimes = times
    }

    // The desktop tool plays at normal speed: JLayer cannot change it, and a development tool does not need to.
    override fun setSpeed(speed: Float) = Unit

    override fun setVolume(volume: Float) {
        volumeLevel = volume
        activeLine?.let(::applyVolume)
    }

    // The gain of a Java Sound line is in decibels. A line without a gain control keeps its volume.
    private fun applyVolume(line: SourceDataLine) {
        if (!line.isControlSupported(FloatControl.Type.MASTER_GAIN)) return
        val gain = line.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
        val decibels = if (volumeLevel <= 0.0001f) gain.minimum else (20.0 * log10(volumeLevel.toDouble())).toFloat()
        gain.value = decibels.coerceIn(gain.minimum, gain.maximum)
    }

    override fun play(items: List<AudioItem>, startIndex: Int, startMillis: Long, playWhenReady: Boolean) {
        require(startIndex in items.indices) { "Audio queue starts at $startIndex but has ${items.size} items" }
        items[startIndex].requirePosition(startMillis)
        val mine = ++generation
        duration = null
        queue = items
        currentItem = items[startIndex]
        paused = !playWhenReady
        skipRequest = NO_SKIP
        seekRequest = NO_SEEK
        position = startMillis
        thread(isDaemon = true, name = "jlayer-audio-$mine") { playList(mine, items, startIndex, startMillis) }
    }

    override fun pause() {
        paused = true
        listener?.onPlayingChanged(false)
    }

    override fun resume() {
        paused = false
        listener?.onPlayingChanged(true)
    }

    override fun skipTo(index: Int, play: Boolean) {
        require(index in queue.indices) { "Audio skip $index is outside ${queue.size} items" }
        paused = !play
        skipRequest = index
        listener?.onPlayingChanged(play)
    }

    override fun seekTo(millis: Long) {
        checkNotNull(currentItem) { "Cannot seek audio to $millis ms without a current item" }.requirePosition(millis)
        seekRequest = millis
    }

    override fun durationMillis(): Long? = duration

    override fun positionMillis(): Long = position

    override fun stop() {
        generation++
        queue = emptyList()
        currentItem = null
    }

    private fun playList(mine: Int, items: List<AudioItem>, startIndex: Int, startMillis: Long) {
        var index = startIndex
        var from = startMillis
        var pass = 1
        var line: SourceDataLine? = null
        try {
            while (index < items.size && generation == mine) {
                duration = null
                currentItem = items[index]
                position = from
                listener?.onItem(index)
                line = playFile(mine, items[index], line, from)
                if (generation != mine) break
                val seek = seekRequest
                if (seek != NO_SEEK) {
                    // Re-read the same source up to the requested time, discarding sound buffered before the seek.
                    seekRequest = NO_SEEK
                    line.flush()
                    from = seek
                    continue
                }
                val skip = skipRequest
                if (skip != NO_SKIP) {
                    skipRequest = NO_SKIP
                    line.flush()
                    index = skip
                    pass = 1
                } else if (pass < repeatTimes && items[index].repeatableAyah) {
                    // The same ayah file or verified timed slice once more.
                    pass++
                } else {
                    index++
                    pass = 1
                }
                if (index < items.size) from = items[index].startMillis
            }
            if (generation == mine) {
                line?.drain()
                listener?.onEnded()
            }
        } catch (failure: Exception) {
            if (generation == mine) listener?.onFailure(index, failure.message ?: failure::class.simpleName.orEmpty())
        } finally {
            line?.close()
            if (activeLine === line) activeLine = null
        }
    }

    // Decode one file from [fromMillis], keeping the line open for the next source with the same format.
    private fun playFile(mine: Int, item: AudioItem, openLine: SourceDataLine?, fromMillis: Long): SourceDataLine {
        var line = openLine
        val bitstream = Bitstream(BufferedInputStream(File(item.file).inputStream()))
        val decoder = Decoder()
        var elapsed = 0.0
        val end = item.clip?.endMillis?.toDouble() ?: Double.POSITIVE_INFINITY
        try {
            while (generation == mine && skipRequest == NO_SKIP && seekRequest == NO_SEEK && elapsed < end) {
                val header = bitstream.readFrame() ?: break
                // Only a VBR header with a frame count gives JLayer a length without scanning the file.
                if (elapsed == 0.0 && header.vbr() && header.max_number_of_frames(0) > 0 && generation == mine) {
                    duration = header.total_ms(0).toLong()
                }
                val next = elapsed + header.ms_per_frame()
                if (next <= fromMillis) {
                    // Before the wanted time: read the frame past without decoding it.
                    elapsed = next
                    bitstream.closeFrame()
                    continue
                }
                val samples = decoder.decodeFrame(header, bitstream) as SampleBuffer
                val format = AudioFormat(decoder.outputFrequency.toFloat(), BITS, decoder.outputChannels, true, false)
                if (line == null) line = AudioSystem.getSourceDataLine(format).apply { open(format); start(); activeLine = this; applyVolume(this) }
                check(line.format.matches(format)) { "The files do not share one audio format: ${item.file}" }
                while (paused && generation == mine && skipRequest == NO_SKIP && seekRequest == NO_SEEK) {
                    if (line.isRunning) line.stop()
                    Thread.sleep(PAUSE_POLL_MILLIS)
                }
                if (generation != mine || skipRequest != NO_SKIP || seekRequest != NO_SEEK) break
                if (!line.isRunning) line.start()
                val frames = samples.bufferLength / decoder.outputChannels
                val first = ceil((fromMillis - elapsed).coerceAtLeast(0.0) * decoder.outputFrequency / 1000).toInt().coerceAtMost(frames)
                val until = if (end >= next) frames else ceil((end - elapsed) * decoder.outputFrequency / 1000).toInt().coerceIn(first, frames)
                val bytes = littleEndian(samples, first * decoder.outputChannels, until * decoder.outputChannels)
                line.write(bytes, 0, bytes.size)
                elapsed = next
                position = minOf(elapsed, end).toLong()
                bitstream.closeFrame()
            }
        } finally {
            bitstream.close()
        }
        return checkNotNull(line) { "${item.file} has no playable frames at $fromMillis ms, clip=${item.clip}" }
    }

    private fun littleEndian(samples: SampleBuffer, first: Int, until: Int): ByteArray {
        val bytes = ByteArray((until - first) * 2)
        val values = samples.buffer
        for (i in first until until) {
            bytes[(i - first) * 2] = values[i].toByte()
            bytes[(i - first) * 2 + 1] = (values[i].toInt() shr 8).toByte()
        }
        return bytes
    }

    private companion object {
        const val NO_SKIP = -1
        const val NO_SEEK = -1L
        const val BITS = 16
        const val PAUSE_POLL_MILLIS = 20L
    }
}
