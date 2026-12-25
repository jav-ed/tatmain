package com.example.quran.feature.downloads.hub

import com.example.quran.core.download.kinds.JuzPacks
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.model.words.plural
import com.example.quran.core.audio.spoken.TranslationVoices
import com.example.quran.core.download.kinds.SpokenPacks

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
    if (total == 0 && !(kind == AssetKind.SpokenTranslation && complete)) return@mapNotNull if (complete) null else KindSummary(kind, "Getting the list ready", hasContent = false, pending = true)
    val own = downloaded.filter { it.kind == kind }
    KindSummary(kind, kindLine(kind, total, own, included), own.isNotEmpty())
}

private fun kindLine(kind: AssetKind, total: Int, own: List<DownloadPack>, included: Int): String = when (kind) {
    AssetKind.Translation -> when {
        included > 0 && own.isEmpty() -> "$included included with Tatmain"
        included > 0 -> "$included included${FACT_SEPARATOR}${own.size} downloaded"
        own.isEmpty() -> "Read in your own language"
        else -> "${own.size} downloaded"
    }
    AssetKind.Recitation -> if (own.isEmpty()) "Hear a voice you connect with" else recitationLine(own)
    AssetKind.SpokenTranslation -> if (own.isEmpty()) "Hear it in ${TranslationVoices.all.size} languages" else spokenLine(own)
    AssetKind.Font -> if (own.isEmpty()) "${plural(total, "face", "faces")} to choose from" else "${own.size} of $total on this phone"
    AssetKind.Adhan -> if (own.isEmpty()) plural(total, "voice", "voices") else "${own.size} of $total on this phone"
    AssetKind.Picture -> if (own.isEmpty()) plural(total, "reciter", "reciters") else "${own.size} of ${plural(total, "reciter", "reciters")} on this phone"
    AssetKind.Background -> if (own.isEmpty()) plural(total, "background", "backgrounds") else "${own.size} of $total on this phone"
    AssetKind.QuranText -> error("The Quran text has no row in the list of kinds")
}

/** A reciter's recitations are saved by surah or by juz; both are named when the reader has both. */
private fun recitationLine(own: List<DownloadPack>): String {
    val reciters = own.map { checkNotNull(it.by) { "A recitation pack names its reciter: ${it.id}" } }.distinct().size
    val juz = own.count { it.id.startsWith(JuzPacks.ID_PREFIX) }
    return "${plural(reciters, "reciter", "reciters")}${FACT_SEPARATOR}${surahsAndJuz(own.size - juz, juz)}"
}

private fun spokenLine(own: List<DownloadPack>): String {
    val juz = own.count { SpokenPacks.isJuz(it.id) }
    return "${own.map { SpokenPacks.voiceOf(it.id).language }.distinct().joinToString()}${FACT_SEPARATOR}${surahsAndJuz(own.size - juz, juz)}"
}

private fun surahsAndJuz(surahs: Int, juz: Int): String =
    listOfNotNull(surahs.takeIf { it > 0 }?.let { plural(it, "surah", "surahs") }, juz.takeIf { it > 0 }?.let { "$it juz" }).joinToString(" and ")
