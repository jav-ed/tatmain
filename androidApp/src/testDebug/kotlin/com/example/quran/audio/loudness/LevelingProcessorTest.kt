package com.example.quran.audio.loudness

import android.app.Application
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessingPipeline
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.exoplayer.source.SinglePeriodTimeline
import com.example.quran.core.audio.engine.AudioItem
import com.example.quran.core.audio.loudness.VoiceLoudness
import com.google.common.collect.ImmutableList
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The leveler holds the last milliseconds of a recording back. None of them may be lost when the next one comes, or the end of an ayah would be cut. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class LevelingProcessorTest {
    @Test
    fun everyFrameOfEachVoiceComesOutWithItsOwnGain() {
        val voices = VoiceLoudness {}
        val pipeline = AudioProcessingPipeline(ImmutableList.of(LevelingProcessor(voices)))
        val format = AudioFormat(44100, 2, C.ENCODING_PCM_16BIT)
        listOf("mp3quran.259", "de.radhan", "someone.new").forEach { voice ->
            val gain = 10.0.pow(voices.gainOf(voice) / 20)
            pipeline.configure(format)
            pipeline.flush(metadataOf(voice))
            val out = play(pipeline, frames = 10_007)
            assertEquals(voice, 10_007 * 2, out.size)
            assertTrue("$voice ends with ${out.takeLast(4)}", out.takeLast(20).all { abs(it - 5000 * gain) <= 3 })
        }
    }

    private fun play(pipeline: AudioProcessingPipeline, frames: Int): List<Short> {
        val out = mutableListOf<Short>()
        fun take() { while (pipeline.output.hasRemaining()) out += pipeline.output.short }
        repeat(frames) { frame ->
            if (frame % 1000 != 0) return@repeat
            val size = minOf(1000, frames - frame)
            val piece = ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder())
            repeat(size * 2) { piece.putShort(5000) }
            piece.flip()
            while (piece.hasRemaining()) { pipeline.queueInput(piece); take() }
        }
        pipeline.queueEndOfStream()
        while (!pipeline.isEnded) take()
        return out
    }

    private fun metadataOf(voice: String): StreamMetadata {
        val item = MediaItem.Builder().setUri("file:///$voice.mp3").setTag(AudioItem("$voice.mp3", "Title", "Name", voice)).build()
        val timeline = SinglePeriodTimeline(1_000_000, true, false, false, null, item)
        return StreamMetadata.Builder().setTimeline(timeline).setPeriodUid(timeline.getUidOfPeriod(0)).build()
    }
}
