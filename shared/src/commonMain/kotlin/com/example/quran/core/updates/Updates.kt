package com.example.quran.core.updates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Something on the phone of which its publisher has made a newer version. [packId] is its download, which says how large the new one is and where it stands while it arrives. */
data class Update(
    val packId: String,
    val name: String,
    /** Who published the new version. */
    val publisher: String,
    /** What is better in it, in our own words, or null when we only know that it is newer. */
    val change: String?,
)

/** One kind of thing that can become newer (a translation today). It knows what is held and what is current, and nothing about the page that shows it. */
interface UpdateSource {
    val waiting: StateFlow<List<Update>>
}

/**
 * The one place that knows what on this phone has a newer version (owner, 2026-12-24), whatever its kind: a new kind is a new [UpdateSource] in the list. Nothing is replaced by itself. The reader
 * takes an update with [take], and what they have stays in use until the new version is here and checked ([com.example.quran.core.download.install.DownloadCenter.update]).
 * What the app keeps current by itself and without a choice (the faces of the reciters, the times of the adhan words) is not a matter for the reader and does not wait here.
 */
class Updates(sources: List<UpdateSource>, scope: CoroutineScope, private val fetch: (packId: String) -> Unit) {
    val waiting: StateFlow<List<Update>> = combine(sources.map { it.waiting }) { lists -> lists.toList().flatten() }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun take(update: Update) = fetch(update.packId)
}
