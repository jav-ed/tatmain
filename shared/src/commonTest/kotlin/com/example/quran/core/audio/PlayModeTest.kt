package com.example.quran.core.audio

import com.example.quran.core.audio.engine.FakeAudioEngine
import com.example.quran.core.audio.engine.FakeAudioLibrary
import kotlin.test.Test
import kotlin.test.assertEquals

/** The speed and repeat choices reach the engine (features A8 and A9), whatever plays and whenever they are chosen. */
class PlayModeTest {
    private val engine = FakeAudioEngine()
    private val controller = PlaybackController(engine, FakeAudioLibrary(surahs = setOf(1, 2)))

    @Test
    fun theSpeedIsPassedToTheEngineAtOnce() {
        controller.playFrom(Reciters.Alafasy, 1, "Al-Faatiha", 1, 7)

        controller.setMode(PlayMode(speed = PlaybackSpeed.Brisk))

        assertEquals(1.25f, engine.playbackSpeed)
    }

    @Test
    fun theSpeedIsKeptWhenAnotherSurahStarts() {
        controller.setMode(PlayMode(speed = PlaybackSpeed.Slow, repeatEach = RepeatTimes.ThreeTimes))

        controller.playFrom(Reciters.Husary, 2, "Al-Baqara", 1, 286)

        assertEquals(0.75f, engine.playbackSpeed)
        assertEquals(3, engine.repeatTimes)
    }

    @Test
    fun everySpeedAndRepeatChoiceHasItsOwnNumber() {
        assertEquals(listOf(0.75f, 1f, 1.25f, 1.5f), PlaybackSpeed.entries.map { it.factor })
        assertEquals(listOf(1, 2, 3, 5, 10), RepeatTimes.entries.map { it.times })
    }
}
