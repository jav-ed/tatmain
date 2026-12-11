package com.example.quran.core.download

import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.download.transfer.FetchRequest
import com.example.quran.core.download.transfer.Retry
import com.example.quran.core.download.transfer.pace.PacedFileFetcher
import com.example.quran.core.download.transfer.pace.RequestPace
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import okio.FileSystem
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Why it exists: above its limit the server of three voices closes to the whole house for seconds, and only a fast connection with a long surah meets it, which no check on a phone would show.
 * The clock is the test's own, the server is in memory.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RequestPaceTest {
    private val files = FileSystem.SYSTEM
    private val root = newTestRoot()
    private val counting = "https://${RequestPace.COUNTING_HOST}/quran/audio/1.mp3"
    private val other = "https://server8.mp3quran.net/1.mp3"

    @AfterTest fun clean() = files.deleteRecursively(root)

    private fun server() = FakeFetcher(files, mutableMapOf(counting to ByteArray(4), other to ByteArray(4)))
    private fun request(url: String, told: MutableList<Retry> = mutableListOf()) = FetchRequest(url, root / "file", 4, onRetry = { told += it })

    @Test
    fun aLongSurahStaysWithinTheLimitTogetherWithThePlayer() = runTest {
        val pace = RequestPace(testTimeSource)
        val sent = mutableListOf<Long>()
        val fake = server().apply { beforeAnswer = { sent += currentTime } }
        val fetcher = PacedFileFetcher(fake, pace)
        repeat(286) { number ->
            fetcher.fetch(request(counting))
            // The player books beside it, as it does on its own thread.
            if (number % 10 == 0) sent += currentTime + pace.reserve(counting).inWholeMilliseconds
        }
        assertEquals(315, sent.size)
        for (from in sent) assertTrue(sent.count { it in from until from + 7_000 } <= 64, "More than 64 requests in the 7 seconds after $from ms")
        assertEquals(0, sent.sorted()[7], "The first eight begin at once")
    }

    @Test
    fun anotherServerIsNotPaced() = runTest {
        val fetcher = PacedFileFetcher(server(), RequestPace(testTimeSource))
        repeat(100) { fetcher.fetch(request(other)) }
        assertEquals(0, currentTime)
    }

    @Test
    fun askedTooOftenIsWaitedOutAndToldThenFails() = runTest {
        var answers = ArrayDeque(listOf(429, 429))
        val fake = server().apply { beforeAnswer = { answers.removeFirstOrNull()?.let { throw DownloadFailure.ServerSaid(it) } } }
        val fetcher = PacedFileFetcher(fake, RequestPace(testTimeSource))
        val told = mutableListOf<Retry>()
        fetcher.fetch(request(counting, told))
        assertEquals(listOf(Retry(2, 3), Retry(3, 3)), told)
        assertEquals(14_000, currentTime)

        answers = ArrayDeque(listOf(429, 429, 429))
        assertEquals(429, assertFailsWith<DownloadFailure.ServerSaid> { fetcher.fetch(request(counting)) }.code)
    }

    @Test
    fun onlyARequestWithoutAnyAnswerIsAskedAgainAfterATimeout() = runTest {
        val fetcher = PacedFileFetcher(server().apply { var first = true; beforeAnswer = { if (first) { first = false; throw DownloadFailure.TimedOut() } } }, RequestPace(testTimeSource))
        val told = mutableListOf<Retry>()
        fetcher.fetch(request(counting, told))
        assertEquals(1, told.size)

        // A cut after the answer began belongs to the installer, and a missing file stays missing.
        val cut = server().apply { cutAfter = 2 }
        assertFailsWith<DownloadFailure.NoConnection> { PacedFileFetcher(cut, RequestPace(testTimeSource)).fetch(request(counting)) }
        val missing = FakeFetcher(files, mutableMapOf())
        assertFailsWith<DownloadFailure.ServerSaid> { PacedFileFetcher(missing, RequestPace(testTimeSource)).fetch(request(counting)) }
        assertEquals(1, missing.requests.size)
    }

    @Test
    fun theConnectionIsAskedForAgainAfterTheWait() = runTest {
        val fake = server()
        var allowed = true
        val fetcher = PacedFileFetcher(fake, RequestPace(testTimeSource))
        repeat(8) { fetcher.fetch(request(counting)) }
        val waiting = FetchRequest(counting, root / "file", 4, beforeSend = { check(allowed) { "held" } })
        allowed = false
        assertFailsWith<IllegalStateException> { fetcher.fetch(waiting) }
        assertEquals(8, fake.requests.size)
    }
}
