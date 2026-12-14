package com.example.quran.core.download.kinds

import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.uniqueBytes

/** Stable catalogue facts. Shared lead-ins count once and a juz never counts as another surah. */
internal class RecitationGroup(val surahs: List<DownloadPack>) {
    val bytes = surahs.uniqueBytes()
}

internal class RecitationIndex private constructor(
    private val groups: Map<String, RecitationGroup>,
    private val byJuz: Map<String, List<DownloadPack>>,
) {
    constructor() : this(emptyMap(), emptyMap())

    fun juzOf(reciterId: String): List<DownloadPack> = byJuz[reciterId].orEmpty()

    operator fun get(reciterId: String): RecitationGroup? = groups[reciterId]

    fun adding(fresh: List<DownloadPack>): RecitationIndex {
        val added = fresh.filter { it.id.startsWith(RecitationPacks.ID_PREFIX) }
            .groupBy { RecitationPacks.reciterAndSurah(it.id).first }
        val juz = fresh.filter { it.id.startsWith(JuzPacks.ID_PREFIX) }
            .groupBy { JuzPacks.reciterAndJuz(it.id).first }
        if (added.isEmpty() && juz.isEmpty()) return this
        return RecitationIndex(
            groups + added.mapValues { (id, packs) -> RecitationGroup(groups[id]?.surahs.orEmpty() + packs) },
            byJuz + juz.mapValues { (id, packs) -> juzOf(id) + packs },
        )
    }
}
