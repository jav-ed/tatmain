package com.example.quran.viewmodel

import com.example.quran.core.data.QuranRepository
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.download.transfer.DownloadFailure
import com.example.quran.core.model.translation.Translation
import com.example.quran.core.search.translation.TranslationResults
import com.example.quran.core.search.translation.TranslationSearch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The translations read so far, so comparing the ayah in all of them (feature S2) reads each file once. [downloads] is the center of the downloads, which is built after this. */
class Translations(private val repository: QuranRepository, private val downloads: () -> DownloadCenter?) {
    private val loaded = mutableMapOf<String, Translation>()
    private val mutex = Mutex()
    private val search = TranslationSearch(::loadForSearch)

    /** A translation by its id, from the build or from the phone, read once and kept. */
    suspend fun get(id: String): Translation = mutex.withLock {
        loaded[id] ?: load(id).also { loaded[id] = it }
    }

    /** Searches every requested installed source without retaining them all in the reader's text cache. */
    suspend fun search(ids: List<String>, query: String, limit: Int): TranslationResults = search.search(ids, query, limit)

    private suspend fun loadForSearch(id: String): Translation = mutex.withLock { loaded[id] } ?: load(id)

    private suspend fun load(id: String): Translation = try {
        repository.loadTranslation(id)
    } catch (changed: DownloadFailure.ChangedAtSource) {
        // The file on the phone is not the one this app knows: it was taken off the phone, so the choices follow before the failure is seen.
        downloads()?.recheck(TranslationPacks.ID_PREFIX + id)
        throw changed
    }

    /** A newer version of [id] took the place of the one read before. */
    suspend fun forget(id: String) = keepOnly(mutex.withLock { loaded.keys.toSet() } + search.held() - id)

    /** Forgets the translations that are not among [ids] any more. */
    suspend fun keepOnly(ids: Set<String>) {
        mutex.withLock { loaded.keys.retainAll(ids) }
        search.keepOnly(ids)
    }
}
