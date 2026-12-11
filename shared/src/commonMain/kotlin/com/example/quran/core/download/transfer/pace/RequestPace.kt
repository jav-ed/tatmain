package com.example.quran.core.download.transfer.pace

import com.example.quran.core.download.transfer.Retry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * How often the app asks a server that counts its requests. Islamic Network allows one address 70 requests in 7 seconds, its CDN of the recitations included, and answers no more for the rest
 * of them when there are more (their FAQ, read on 2026-12-01). A long surah is up to 286 small files, which a good connection asks for faster than that.
 *
 * One object for the whole process: the downloads and the player are counted together, as the server does. At most [STARTS] requests begin in any [WINDOW], which leaves room below the limit
 * for a second phone in the same house. A short surah still begins at once.
 */
class RequestPace(clock: TimeSource = TimeSource.Monotonic) {
    private val origin = clock.markNow()
    private val held = MutableStateFlow(Held())

    /** Whether the server of [url] counts its requests. Every other address is asked as before. */
    fun applies(url: String): Boolean = url.startsWith("https://") && url.removePrefix("https://").substringBefore('/').lowercase() == COUNTING_HOST

    /** Books the next request to [url] and says how long to wait before sending it. */
    fun reserve(url: String): Duration {
        if (!applies(url)) return Duration.ZERO
        while (true) {
            val before = held.value
            val now = origin.elapsedNow()
            val room = if (before.starts.size < STARTS) Duration.ZERO else before.starts.first() + WINDOW
            val start = maxOf(now, room, before.until)
            if (held.compareAndSet(before, before.copy(starts = (before.starts + start).takeLast(STARTS)))) return start - now
        }
    }

    /** The server of [url] said that it was asked too often: nothing is asked there until its count has started again. */
    fun hold(url: String) {
        check(applies(url)) { "Only a server that counts its requests is waited for: $url" }
        while (true) {
            val before = held.value
            if (held.compareAndSet(before, before.copy(until = maxOf(before.until, origin.elapsedNow() + COUNT_LASTS)))) return
        }
    }

    private data class Held(val starts: List<Duration> = emptyList(), val until: Duration = Duration.ZERO)

    companion object {
        const val COUNTING_HOST = "cdn.islamic.network"
        const val STARTS = 8
        val WINDOW = 1.seconds

        /** How long the server counts, and so the longest time it stays closed to an address that asked too often. */
        val COUNT_LASTS = 7.seconds

        /** What the server answers then. */
        const val ASKED_TOO_OFTEN = 429

        /** The first try and two more, like the times of a voice (QudTimesStore): then the reader's own "Try again". */
        const val TRIES = 3

        /** The words of the try that follows the [failed]th one, counted from 1. */
        fun retryAfter(failed: Int) = Retry(failed + 1, TRIES)
    }
}
