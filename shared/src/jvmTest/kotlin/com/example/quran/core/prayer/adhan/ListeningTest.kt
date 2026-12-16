package com.example.quran.core.prayer.adhan

import java.io.File
import com.example.quran.core.prayer.adhan.words.ListeningTimeline
import com.example.quran.core.prayer.model.Prayer
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal suspend fun studyFor(voice: AdhanVoice): ListeningTimeline {
    val file = File(System.getProperty("quran.assets.dir"), "Timings/Adhan/${voice.id}-v1.json")
    return ListeningTimeline.decoder().decode(voice, file.readText())
}

class ListeningTest {
    @Test
    fun eachVoiceHasItsOwnAudibleEnvelope() = runBlocking {
        val voices = AdhanVoices.load()
        val signatures = voices.map { voice ->
            val wave = VoiceWaveform.forVoice(voice)
            val narrow = wave.bars(61)
            assertEquals(61, narrow.size)
            assertTrue(narrow.all { it in 0f..1f })
            assertEquals(1f, narrow.max())
            assertEquals(576, wave.bars(1000).size)
            narrow.toList()
        }
        assertEquals(voices.size, signatures.distinct().size)
    }

    @Test
    fun aShortSampleUsesOnlyItsPartOfTheWaveform() {
        val levels = List(576) { if (it < 288) 20 else 100 }
        val wave = VoiceWaveform.parse("sample|1|1000|17000|${levels.joinToString(",")}").getValue("sample")
        assertTrue(wave.bars(80, 8000).all { it == .2f })
        assertEquals(1f, wave.bars(80).last())
        assertFailsWith<IllegalArgumentException> { wave.bars(80, 16001) }
    }

    @Test
    fun invalidOrMismatchedWaveformFails() = runBlocking {
        assertFailsWith<IllegalArgumentException> { VoiceWaveform.parse("a|5|0|1|0,56") }
        val voice = AdhanVoices.byId(AdhanVoices.DEFAULT_ID)
        assertFailsWith<IllegalStateException> { VoiceWaveform.forVoice(voice.copy(startMs = 0)) }
        Unit
    }

    @Test
    fun originalClockBecomesListeningTimeExactlyOnce() = runBlocking {
        val voice = AdhanVoices.byId(AdhanVoices.DEFAULT_ID)
        val study = assertNotNull(studyFor(voice))
        assertEquals(15, study.cues.size)
        assertEquals(50, study.cues.sumOf { it.latinRanges.size })
        assertEquals(1080, study.cues.first().startMs)
        assertEquals(-1, study.cues.first().wordAt(1079))
        assertEquals(0, study.cues.first().wordAt(1080))
        assertEquals(1, study.cues.first().wordAt(5670))
        for ((at, word) in listOf(85160 to 2, 202300 to 1, 203340 to 2, 203880 to 3)) {
            val elapsed = at - voice.startMs
            val cue = study.cues[study.indexAt(elapsed)]
            assertEquals(word - 1, cue.wordAt(elapsed - 1))
            assertEquals(word, cue.wordAt(elapsed))
        }
        assertEquals(182350, study.cues.last().startMs)
        assertEquals(13, study.indexAt(182349))
        assertEquals(14, study.indexAt(182350))
        assertEquals(voice.lengthMs, study.interval(14, voice.lengthMs).endMs)
        assertEquals(study.cues[1].startMs, study.interval(0, voice.lengthMs).endMs)
        assertNull(ListeningTimeline.load(voice, null))
    }

    @Test
    fun publishedDraftsCoverTheCatalogueAndStayOutOfPublicPlayback() = runBlocking {
        val voices = AdhanVoices.load()
        val studies = voices.map { voice ->
            assertNull(ListeningTimeline.load(voice, null))
            val study = assertNotNull(studyFor(voice))
            val fajr = voice.supports(Prayer.FAJR)
            assertEquals(if (fajr) 17 else 15, study.cues.size)
            assertEquals(if (fajr) 58 else 50, study.cues.sumOf { it.latinRanges.size })
            val repeats = study.cues.filter { it.phrase.id == "salatu-khayr" }
            assertEquals(if (fajr) listOf(184300, 194220) else emptyList(), repeats.map { it.startMs })
            study
        }
        assertEquals(122, studies.sumOf { it.cues.size })
        assertEquals(408, studies.sumOf { it.cues.sumOf { cue -> cue.arabicRanges.size } })
    }

    @Test
    fun trailingSpeechHasNoActivePhraseAndCannotEnterTheFinalLoop() = runBlocking {
        for ((id, cutoff) in mapOf("malmo-2012" to 237200, "andrewler" to 159840)) {
            val voice = AdhanVoices.byId(id)
            val timeline = assertNotNull(studyFor(voice))
            val last = timeline.cues.lastIndex
            assertEquals(last, timeline.indexAt(cutoff - 1))
            assertEquals(timeline.cues.size, timeline.indexAt(cutoff))
            assertEquals(cutoff, timeline.interval(last, voice.lengthMs).endMs)
        }
    }

    @Test
    fun wrongOpeningCannotReuseAWordStudy() = runBlocking {
        val voice = AdhanVoices.byId(AdhanVoices.DEFAULT_ID)
        assertFailsWith<IllegalArgumentException> { studyFor(voice.copy(startMs = 450)) }
        Unit
    }

    @Test
    fun previewOptionsAreTemporaryAndCannotAffectAScheduledCall() {
        val player = FixedAdhanPlayer { 180000 }
        val voice = AdhanVoices.DEFAULT_ID
        player.preview(voice)
        player.seekTo(5000)
        player.pause()
        player.configurePreview(PreviewOptions(PreviewRate.Gentle, PreviewLoop(1000, 9000)))
        assertEquals(AdhanPlayback.Paused(voice), player.state.value)
        assertEquals(5000, player.progress.value?.positionMs)
        assertFailsWith<IllegalArgumentException> { player.configurePreview(PreviewOptions(loop = PreviewLoop(1, 200000))) }
        player.preview("aladhan-a2")
        assertEquals(PreviewOptions(), player.options.value)
        player.state.value = AdhanPlayback.Playing(voice, Prayer.DHUHR)
        assertFalse(player.state.value.isPreview)
        assertFailsWith<IllegalStateException> { player.configurePreview(PreviewOptions(PreviewRate.Slow)) }
        player.stopPreview()
        assertTrue(player.state.value.isCall)
    }
}
