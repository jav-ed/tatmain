package com.example.quran.core.translations.updates

import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.kinds.TranslationPacks
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.joinedWithAnd
import com.example.quran.core.language.words.ReaderMistakesText
import com.example.quran.core.language.words.SharedStatesText
import com.example.quran.core.translations.list.TranslationList
import com.example.quran.core.translations.mistakes.KnownMistake
import com.example.quran.core.translations.mistakes.place
import com.example.quran.core.updates.Update
import com.example.quran.core.updates.UpdateSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The downloaded translations of which our [list] names a newer version than the file on the phone. Translations that ship with the app become newer with the app. */
class TranslationUpdates(private val list: TranslationList, private val center: DownloadCenter, private val store: DownloadStore, scope: CoroutineScope) : UpdateSource {
    private val _waiting = MutableStateFlow<List<Update>>(emptyList())
    override val waiting: StateFlow<List<Update>> = _waiting.asStateFlow()

    init {
        scope.launch {
            // The packs on the phone stay the same when one of them becomes newer, so the files are looked at after every change of the store too.
            combine(center.installed.filterNotNull(), center.inventoryRevision) { packs, _ -> packs }.collectLatest { packs ->
                _waiting.value = withContext(Dispatchers.Default) { packs.filter { it.kind == AssetKind.Translation && store.isReady(it) }.mapNotNull(::updateOf) }
            }
        }
    }

    private fun updateOf(pack: DownloadPack): Update? {
        val current = checkNotNull(pack.version) { "${pack.id} has no version" }
        val held = TranslationVersion.held(store, pack)
        if (!TranslationVersion.isNewer(current, held)) return null
        val id = TranslationPacks.translationId(pack.id)
        val still = list.mistakesIn(id, current).all.toSet()
        return Update(pack.id, "${pack.shownDetail} · ${pack.title}", pack.provider.displayName, correctedWords(list.mistakesIn(id, held).all.filter { it !in still }), current)
    }
}

/** "26:50 to 26:75 are corrected." or "2:25, 2:30, 2:35 and 64 other places are corrected.", or null when no known mistake went. */
internal fun correctedWords(gone: List<KnownMistake>): String? {
    if (gone.isEmpty()) return null
    val named = gone.take(NAMED_PLACES).map { it.place }
    val others = gone.size - named.size
    val places = when {
        others > 0 -> ReaderMistakesText.others(others, named.reduce(SharedStatesText::comma))
        else -> named.joinedWithAnd()
    }
    return if (gone.size == 1 && gone.single().run { first == last }) ReaderMistakesText.correctedOne(places) else ReaderMistakesText.correctedMany(places)
}

private const val NAMED_PLACES = 3
