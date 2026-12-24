package com.example.quran.core.updates

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Something on the phone of which its publisher has made a newer version. [packId] is its download, which says how large the new one is and where it stands while it arrives. */
data class Update(
    val packId: String,
    val name: String,
    /** Who published the new version. */
    val publisher: String,
    /** What is better in it, in our own words, or null when we only know that it is newer. */
    val change: String?,
    /** The version its publisher gave the new one. */
    val version: String,
) {
    /** This very version of this very thing, so closing its offer says nothing about the next version. */
    val key: String get() = "$packId@$version"
}

/** One kind of thing that can become newer (a translation today). It knows what is held and what is current, and nothing about the page that shows it. */
interface UpdateSource {
    val waiting: StateFlow<List<Update>>
}

/**
 * The one place that knows what on this phone has a newer version (owner, 2026-12-24), whatever its kind: a new kind is a new [UpdateSource] in the list. Nothing is replaced by itself. The reader
 * takes an update with [take], and what they have stays in use until the new version is here and checked ([com.example.quran.core.download.install.DownloadCenter.update]).
 * What the app keeps current by itself and without a choice (the faces of the reciters, the times of the adhan words) is not a matter for the reader and does not wait here.
 */
class Updates(sources: List<UpdateSource>, private val scope: CoroutineScope, private val closed: ClosedUpdates, private val fetch: (packId: String) -> Unit) {
    val waiting: StateFlow<List<Update>> = combine(sources.map { it.waiting }) { lists -> lists.toList().flatten() }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    // Null until they are read, so nothing is offered for a moment that the reader had closed.
    private val closedKeys = MutableStateFlow<Set<String>?>(null)

    /** What is offered to the reader where they are: [waiting] without what they closed. */
    val offered: StateFlow<List<Update>> = combine(waiting, closedKeys) { all, keys -> if (keys == null) emptyList() else all.filter { it.key !in keys } }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        scope.launch { closedKeys.value = closed.load() }
    }

    fun take(update: Update) = fetch(update.packId)

    /** The reader does not want this version now. It is not offered again and still waits in Downloads. */
    fun close(update: Update) {
        // Only what still waits is remembered, so the list never grows.
        val keys = (closedKeys.value.orEmpty() intersect waiting.value.map { it.key }.toSet()) + update.key
        closedKeys.value = keys
        scope.launch { closed.save(keys) }
    }
}
