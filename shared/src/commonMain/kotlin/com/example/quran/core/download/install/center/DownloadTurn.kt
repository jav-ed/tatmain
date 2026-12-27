package com.example.quran.core.download.install.center

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * One start of the app at a time works in the downloads folder. Android can start the app over itself in one process (the restore of a backup does it), and it makes the new start before it
 * takes the old one down. Each has its own [DownloadCenter][com.example.quran.core.download.install.DownloadCenter], and two of them writing the same staging files stopped the app.
 * So everything that fetches or writes there runs in the scope given here, never in the scope of the screens.
 */
class DownloadTurn {
    private val lock = Mutex()
    private var current: Job? = null

    /** The scope for the downloads of a new start, a child of [scope]. The start before it is stopped first, and has closed its files and saved its queue when this returns. */
    suspend fun take(scope: CoroutineScope): CoroutineScope = lock.withLock {
        current?.cancelAndJoin()
        val turn = SupervisorJob(scope.coroutineContext.job)
        current = turn
        CoroutineScope(scope.coroutineContext + turn)
    }
}
