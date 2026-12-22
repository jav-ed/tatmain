package com.example.quran.core.prayer.adhan.words

import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.policy.PolicyFileFetcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * The statuses of a published file of times that the app plays by. The files of release 1 say "draft", because they were published before the owner checked them (2026-12-22); a later release may say "checked".
 */
internal val PUBLISHED = setOf("draft", "checked")

internal data class TimingStatus(
    val voices: Map<String, String> = emptyMap(),
    val installed: Set<String> = emptySet(),
    val pending: Set<String> = emptySet(),
    val checkedAt: Long = 0,
    val release: Long = 0,
    val busy: Boolean = false,
    val notice: String? = null,
    val problem: String? = null,
    val separate: Set<String> = emptySet(),
)

/** Where the times of the words come from. All player surfaces read the same local snapshot. */
abstract class TimingSource {
    internal abstract suspend fun current(id: String): ListeningTimeline?
    internal open suspend fun local(id: String): ListeningTimeline? = current(id)
}

abstract class TimingUpdates : TimingSource() {
    internal abstract val status: StateFlow<TimingStatus>
    internal abstract fun start(center: DownloadCenter, fetcher: PolicyFileFetcher, scope: CoroutineScope)
    internal abstract fun check(add: Set<String> = emptySet())
    internal abstract fun remove(ids: Set<String>)
    internal abstract fun dismiss()
}
