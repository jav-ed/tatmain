package com.example.quran.core.download.install.center

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.quran.core.download.kinds.RecitationIndex
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack

/**
 * The packs the download center knows: all of them, by id, by kind and the index of the recitations among them. The list only grows ([add]); what state each pack is in
 * is the center's job. Read and changed on the main thread, like the center. [byKind] and [recitations] are Compose state, so a screen that reads them sees new packs.
 */
internal class KnownPacks(packs: List<DownloadPack>) {
    var all: List<DownloadPack> = packs
        private set

    // Catalogue membership changes only at registration. Screens must not filter all packs on a queue or byte update.
    var byKind by mutableStateOf(packs.groupBy { it.kind })
        private set

    var recitations by mutableStateOf(RecitationIndex().adding(packs))
        private set

    private val byId = packs.associateBy { it.id }.toMutableMap()

    operator fun contains(id: String): Boolean = id in byId

    fun pack(id: String): DownloadPack = byId[id] ?: error("There is no pack with the id $id")

    /** The packs of [more] that are not known yet. */
    fun fresh(more: List<DownloadPack>): List<DownloadPack> = more.filter { it.id !in byId }

    /** Makes [fresh] known. [index] may be made beforehand off the main thread (the recitations are many). */
    fun add(fresh: List<DownloadPack>, index: RecitationIndex = recitations.adding(fresh)) {
        recitations = index
        val added: Map<AssetKind, List<DownloadPack>> = fresh.groupBy { it.kind }
        byKind = byKind + added.mapValues { (kind, group) -> byKind[kind].orEmpty() + group }
        fresh.forEach { byId[it.id] = it }
        all = all + fresh
    }
}
