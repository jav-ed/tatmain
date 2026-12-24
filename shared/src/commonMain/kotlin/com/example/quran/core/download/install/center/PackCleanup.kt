package com.example.quran.core.download.install.center

import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.model.DownloadPack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The removals that still work on the disk, one per pack, so a new request for the same pack can wait for the old one to end. */
internal class PackCleanup(private val store: DownloadStore, private val scope: CoroutineScope) {
    private val jobs = mutableMapOf<String, Job>()

    fun isRunning(id: String): Boolean = jobs[id]?.isActive == true

    /** Whether a removal was asked for since the last request for the pack, even when it has ended. */
    operator fun contains(id: String): Boolean = id in jobs

    fun remove(pack: DownloadPack) {
        if (isRunning(pack.id)) return
        // Known before it starts: the removal itself may ask whether one is running.
        val job = scope.launch(start = CoroutineStart.LAZY) { store.remove(pack) }
        jobs[pack.id] = job
        job.start()
    }

    /** Waits for the removal of [id] and forgets it. */
    suspend fun await(id: String) {
        jobs.remove(id)?.join()
    }

    suspend fun awaitAll() = jobs.values.toList().forEach { it.join() }
}
