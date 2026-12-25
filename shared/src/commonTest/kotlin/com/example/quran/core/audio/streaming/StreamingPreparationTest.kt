package com.example.quran.core.audio.streaming

import com.example.quran.core.audio.PlaybackController
import com.example.quran.core.audio.PlayerState
import com.example.quran.core.audio.Reciter
import com.example.quran.core.audio.Reciters
import com.example.quran.core.audio.SurahLookup
import com.example.quran.core.audio.SurahSummary
import com.example.quran.core.audio.engine.AudioLibrary
import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import com.example.quran.core.download.transfer.Retry
import com.example.quran.core.model.AyahRef
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** 9/10: a late provider response must never start unwanted sound; retry must retain the requested passage. */
@OptIn(ExperimentalCoroutinesApi::class)
class StreamingPreparationTest {
    @Test
    fun stopPreventsALatePreparationFromStartingSound() = runTest {
        val gate = CompletableDeferred<Unit>()
        val engine = FakeAudioEngine()
        val controller = PlaybackController(engine, DelayedLibrary(mapOf(1 to gate)), this)
        controller.playFrom(Reciters.Alafasy, 1, "Surah 1", 1, 7)
        runCurrent()
        assertIs<PlayerState.Preparing>(controller.state.value)
        controller.stop()
        gate.complete(Unit)
        runCurrent()
        assertEquals(PlayerState.Idle, controller.state.value)
        assertTrue(engine.items.isEmpty())
    }

    @Test
    fun aReplacedRequestCannotOverwriteTheNewOne() = runTest {
        val old = CompletableDeferred<Unit>()
        val latest = CompletableDeferred<Unit>()
        val engine = FakeAudioEngine()
        val controller = PlaybackController(engine, DelayedLibrary(mapOf(1 to old, 2 to latest)), this)
        controller.playFrom(Reciters.Alafasy, 1, "Surah 1", 1, 7)
        runCurrent()
        controller.playFrom(Reciters.Alafasy, 2, "Surah 2", 1, 3)
        runCurrent()
        latest.complete(Unit)
        runCurrent()
        assertEquals(AyahRef(2, 1), assertIs<PlayerState.Playing>(controller.state.value).ayah)
        old.complete(Unit)
        runCurrent()
        assertEquals(AyahRef(2, 1), assertIs<PlayerState.Playing>(controller.state.value).ayah)
    }

    // With the screen off nothing holds the phone awake once a surah has ended, so what the next one needs must be there by then.
    @Test
    fun theNextSurahIsPreparedWhileThisOnePlaysAndStartsAtOnce() = runTest {
        val engine = FakeAudioEngine()
        val controller = PlaybackController(engine, DelayedLibrary(mapOf(1 to CompletableDeferred(Unit), 2 to CompletableDeferred(Unit))), this)
        controller.surahLookup = SurahLookup { SurahSummary("Surah $it", 7) }
        controller.playFrom(Reciters.Alafasy, 1, "Surah 1", 1, 7)
        runCurrent()

        engine.finish()

        assertEquals(AyahRef(2, 1), assertIs<PlayerState.Playing>(controller.state.value).ayah)
        assertEquals(false, engine.stopped)
        controller.stop()
    }

    @Test
    fun anExplicitRetryRetainsTheRangeAndFailedAyah() {
        val engine = FakeAudioEngine()
        val controller = PlaybackController(engine, FakeAudioLibrary(setOf(2)))
        controller.playRange(Reciters.Alafasy, 2, "Surah 2", 2, 3, 4)
        engine.fail(1, "Connection interrupted")
        assertTrue(assertIs<PlayerState.Problem>(controller.state.value).retryable)
        controller.retry()
        val resumed = assertIs<PlayerState.Playing>(controller.state.value)
        assertEquals(2..3, resumed.range)
        assertEquals(AyahRef(2, 3), resumed.ayah)
        assertEquals(1, engine.index)
    }

    private class DelayedLibrary(private val gates: Map<Int, CompletableDeferred<Unit>>) : AudioLibrary by FakeAudioLibrary(setOf(1, 2)) {
        private val prepared = mutableSetOf<Int>()
        override fun needsPreparation(reciter: Reciter, surah: Int, ayahCount: Int) = surah !in prepared
        override suspend fun prepare(reciter: Reciter, surah: Int, ayahCount: Int, onRetry: (Retry) -> Unit) {
            // Model a provider completion that arrives even after its original request was cancelled.
            withContext(NonCancellable) { gates.getValue(surah).await(); prepared += surah }
        }
    }
}
