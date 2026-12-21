package com.example.quran.core.download.install.center

import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.transfer.Retry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class ProgressUpdatesTest {
    @Test
    fun aBurstOfChunksPublishesOnlyTheLatestCountAtEachInterval() {
        val clock = TestTimeSource()
        val updates = ProgressUpdates(clock)
        val seen = (0L until 1000).filter { bytes ->
            // Once a size hint is exceeded the reported total grows with every chunk.
            val publish = updates.shouldPublish(InstallProgress.Fetching(bytes, maxOf(10L, bytes), 1, 1))
            clock += 1.milliseconds
            publish
        }
        assertEquals(listOf(0L, 200L, 400L, 600L, 800L), seen)
    }

    @Test
    fun retriesFirstBytesAndPhaseChangesDoNotWaitForTheClock() {
        val updates = ProgressUpdates(TestTimeSource())
        val first = InstallProgress.Fetching(1, 100, 1, 100)
        assertTrue(updates.shouldPublish(first))
        assertTrue(updates.shouldPublish(InstallProgress.TryingAgain(Retry(2, 3))))
        assertTrue(updates.shouldPublish(first))
        val checks = (1..100).filter { updates.shouldPublish(InstallProgress.Checking(it, 100)) }
        assertEquals(listOf(1, 100), checks)
        assertTrue(updates.shouldPublish(InstallProgress.Placing))
    }
}
