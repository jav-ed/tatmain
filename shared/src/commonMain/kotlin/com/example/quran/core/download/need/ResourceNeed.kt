package com.example.quran.core.download.need

import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.PackState

/**
 * What a screen uses that the reader may not have yet (smart capture, Project_Manag/Docs/Design/Navigation/downloads_Center.md): the screen names its packs, the app notices which are missing and asks once.
 * It never downloads by itself ([asset delivery](Project_Manag/Docs/Decisions/asset_Delivery.md): nothing invisible starts from opening a screen).
 */
class ResourceNeed(val id: String, val packs: List<DownloadPack>) {
    /**
     * The packs to ask for: only those the reader never started. One that is here, on its way, stopped or failed is already the reader's decision, so it is never offered again by itself
     * (a failed one is a problem to say, and its row says it).
     */
    fun missing(states: Map<String, PackState>): List<DownloadPack> = packs.filter { states[it.id] == PackState.NotYet }
}
