package com.example.quran.core.prayer.adhan.words

import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.policy.PolicyFileFetcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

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

/** Only review builds supply the draft service. All player surfaces read the same local snapshot. */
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
