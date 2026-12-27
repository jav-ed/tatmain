package com.example.quran.feature.downloads.hub

import com.example.quran.core.download.kinds.JuzPacks
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.language.words.DownloadsPageText
import com.example.quran.core.language.words.PlayerSpokenText
import com.example.quran.core.language.words.SharedCountsText
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.download.kinds.SpokenPacks
import com.example.quran.core.language.words.SharedStatesText

/** What the row of a kind says: [line] in words, and whether the reader has anything of it on the phone. A [pending] row is a kind whose list is still being prepared. */
internal class KindSummary(val kind: AssetKind, val line: String, val hasContent: Boolean, val pending: Boolean = false)

/** The kinds in the order the center lists them. */
private val KIND_ORDER = listOf(AssetKind.Translation, AssetKind.Recitation, AssetKind.SpokenTranslation, AssetKind.Font, AssetKind.Adhan, AssetKind.Background, AssetKind.Picture)

/**
 * One summary per kind the platform can offer. [catalogue] is every pack the center knows, [downloaded] the packs the reader owns (shared files are counted by the storage
 * split, not here), [included] the translations that come with the app. [complete] says the whole catalogue is read: the recitations arrive last, so until then a kind
 * without a pack is pending and keeps its place (a row that pops in later moves the page under the reader's thumb); once it is complete a kind without a single pack is left
 * out, because a row that offers nothing is a dead end. The translations read aloud join the catalogue by language, when a page is opened, so their row stands without a pack where the
 * platform [readsTranslations].
 */
internal fun kindSummaries(catalogue: Map<AssetKind, List<DownloadPack>>, downloaded: List<DownloadPack>, included: Int, complete: Boolean, readsTranslations: Boolean): List<KindSummary> = KIND_ORDER.mapNotNull { kind ->
    val total = catalogue[kind].orEmpty().size
    if (kind == AssetKind.Background && total == 0) return@mapNotNull null
    if (kind == AssetKind.SpokenTranslation && !readsTranslations) return@mapNotNull null
    if (total == 0 && !(kind == AssetKind.SpokenTranslation && complete)) return@mapNotNull if (complete) null else KindSummary(kind, PlayerSpokenText.gettingList, hasContent = false, pending = true)
    val own = downloaded.filter { it.kind == kind }
    KindSummary(kind, kindLine(kind, total, own, included), own.isNotEmpty())
}

private fun kindLine(kind: AssetKind, total: Int, own: List<DownloadPack>, included: Int): String = when (kind) {
    AssetKind.Translation -> when {
        included > 0 && own.isEmpty() -> DownloadsPageText.included(included)
        included > 0 -> DownloadsPageText.includedAnd(included, FACT_SEPARATOR, own.size)
        own.isEmpty() -> DownloadsPageText.ownLanguage
        else -> DownloadsPageText.downloaded(own.size)
    }
    AssetKind.Recitation -> if (own.isEmpty()) DownloadsPageText.hearVoice else recitationLine(own)
    AssetKind.SpokenTranslation -> if (own.isEmpty()) DownloadsPageText.hearLanguages(TranslationVoices.all.size) else spokenLine(own)
    AssetKind.Font -> if (own.isEmpty()) DownloadsPageText.toChoose(SharedCountsText.fonts(total)) else DownloadsPageText.ofOnPhone(own.size, total)
    AssetKind.Adhan -> if (own.isEmpty()) SharedCountsText.voices(total) else DownloadsPageText.ofOnPhone(own.size, total)
    AssetKind.Picture -> if (own.isEmpty()) SharedCountsText.reciters(total) else DownloadsPageText.ofOnPhone(own.size, SharedCountsText.reciters(total))
    AssetKind.Background -> if (own.isEmpty()) SharedCountsText.backgrounds(total) else DownloadsPageText.ofOnPhone(own.size, total)
    AssetKind.QuranText -> error("The Quran text has no row in the list of kinds")
}

/** A reciter's recitations are saved by surah or by juz; both are named when the reader has both. */
private fun recitationLine(own: List<DownloadPack>): String {
    val reciters = own.map { checkNotNull(it.by) { "A recitation pack names its reciter: ${it.id}" } }.distinct().size
    val juz = own.count { it.id.startsWith(JuzPacks.ID_PREFIX) }
    return "${SharedCountsText.reciters(reciters)}${FACT_SEPARATOR}${surahsAndJuz(own.size - juz, juz)}"
}

private fun spokenLine(own: List<DownloadPack>): String {
    val juz = own.count { SpokenPacks.isJuz(it.id) }
    return "${own.map { SpokenPacks.voiceOf(it.id).languageName }.distinct().joinToString()}${FACT_SEPARATOR}${surahsAndJuz(own.size - juz, juz)}"
}

private fun surahsAndJuz(surahs: Int, juz: Int): String =
    listOfNotNull(surahs.takeIf { it > 0 }?.let(SharedCountsText::surahs), juz.takeIf { it > 0 }?.let { SharedCountsText.juz(it) }).reduce(SharedStatesText::and)
