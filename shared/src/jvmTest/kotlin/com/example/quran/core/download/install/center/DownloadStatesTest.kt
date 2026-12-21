package com.example.quran.core.download.install.center

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshotFlow
import com.example.quran.core.download.model.InstallProgress
import com.example.quran.core.download.model.PackState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class DownloadStatesTest {
    @Test
    fun onlyTheProgressReaderFollowsByteChanges() = runBlocking {
        val attempt = PackState.Working(InstallProgress.Starting)
        val states = DownloadStates(mapOf("audio" to attempt, "font" to PackState.Ready))
        val before = states.states.value
        val bytes = InstallProgress.Fetching(50, 100, 1, 1)
        val next = async(start = CoroutineStart.UNDISPATCHED) {
            withTimeout(3_000) { snapshotFlow { attempt.progress }.first { it is InstallProgress.Fetching } }
        }
        attempt.progress = bytes
        Snapshot.sendApplyNotifications()
        assertEquals(bytes, next.await())
        assertSame(before, states.states.value)

        states.applyChanges(mapOf("audio" to PackState.Paused(50)))
        attempt.progress = InstallProgress.Placing
        assertSame(attempt, before.getValue("audio"))
        assertEquals(PackState.Paused(50), states.states.value.getValue("audio"))
        assertEquals(setOf("audio"), states.open)
        states.applyChanges(mapOf("audio" to PackState.Ready))
        assertEquals(emptySet(), states.open)
        assertEquals(emptySet(), states.activeIds)
        assertEquals(setOf("font", "audio"), states.readyIds)
        states.applyChanges(mapOf("font" to PackState.NotYet, "audio" to PackState.WaitingForWifi))
        assertEquals(setOf("audio"), states.activeIds)
        assertEquals(emptySet(), states.readyIds)
        states.applyChanges(mapOf("audio" to PackState.NotYet))
        assertEquals(emptySet(), states.open)
    }
}
