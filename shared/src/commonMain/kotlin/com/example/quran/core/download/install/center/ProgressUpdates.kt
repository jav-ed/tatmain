package com.example.quran.core.download.install.center

import com.example.quran.core.download.model.InstallProgress
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/** One install at a time. Limit catalogue copies without delaying the transfer or scheduling a late update after a pause. */
internal class ProgressUpdates(clock: TimeSource = TimeSource.Monotonic) {
    private val start = clock.markNow()
    private var next = Duration.ZERO
    private var last: InstallProgress? = null

    fun shouldPublish(progress: InstallProgress): Boolean {
        val now = start.elapsedNow()
        val repeated = when (progress) {
            is InstallProgress.Fetching -> last is InstallProgress.Fetching
            is InstallProgress.Checking -> last is InstallProgress.Checking && progress.fileNumber < progress.fileCount
            else -> false
        }
        if (repeated && now < next) return false
        last = progress
        next = now + 200.milliseconds
        return true
    }
}
