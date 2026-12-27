package com.example.quran.core.prayer.call

import com.example.quran.core.language.words.PrayerCallPageText
import com.example.quran.core.prayer.adhan.AdhanVolume
import kotlinx.coroutines.flow.StateFlow

/** A delivery check is independent of the weekly plan. Only the receiver can confirm delivery. */
sealed interface PrayerTest {
    data object Idle : PrayerTest
    data class Pending(val id: String, val dueMillis: Long, val voiceId: String?, val volume: AdhanVolume) : PrayerTest {
        fun secondsLeft(now: Long) = ((dueMillis - now + 999) / 1000).coerceIn(0, DELAY_SECONDS.toLong()).toInt()

        // Reject stale callbacks after cancellation, another test, a clock change or a long delay.
        fun accepts(token: String, now: Long) = token == id && now - dueMillis in 0..GRACE_MS
        fun expired(now: Long) = now - dueMillis !in -DELAY_SECONDS * 1000L..GRACE_MS
    }
    data class Sent(val sound: Boolean, val scheduled: Boolean) : PrayerTest
    data class Failed(val message: String) : PrayerTest

    companion object {
        const val DELAY_SECONDS = 15
        const val SOUND_SECONDS = 8
        const val GRACE_MS = 15_000L
        const val PREFIX = "notification-test-"

        const val SAMPLE_ID = "sample"

        fun notification(id: String, dueMillis: Long, voiceId: String?, volume: AdhanVolume, scheduled: Boolean) =
            CallNotice(id, dueMillis / 1000, PrayerCallPageText.testTitle, when {
                voiceId != null -> PrayerCallPageText.testAdhan
                scheduled -> PrayerCallPageText.testArrived
                else -> PrayerCallPageText.testWorks
            }, reminder = false, voiceId = voiceId, volume = volume)
    }
}

interface PrayerTestControl {
    val state: StateFlow<PrayerTest>
    fun start(voiceId: String?, volume: AdhanVolume, scheduled: Boolean = true)
    fun cancel(id: String)
    fun refresh()

    // The alarm receiver and taps run on the main thread. Whichever consumes this ticket first wins.
    fun runNow(id: String) {
        val pending = state.value as? PrayerTest.Pending ?: return
        if (pending.id != id) return
        cancel(id)
        start(pending.voiceId, pending.volume, scheduled = false)
    }
}
