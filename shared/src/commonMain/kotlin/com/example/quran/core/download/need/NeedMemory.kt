package com.example.quran.core.download.need

import com.example.quran.core.download.model.DownloadPack

/**
 * The asks the reader said "Not now" to, kept on the phone. Each is remembered as the need and the pack together, so what the reader declined stays quiet for good, and a pack added in a later
 * version is a new thing to ask about once. Declining one need never silences another.
 */
data class NeedMemory(val declined: Set<String> = emptySet()) {
    /** True when everything [missing] was already declined for [need], so the screen has nothing to ask. Nothing missing is quiet too. */
    fun isQuiet(need: ResourceNeed, missing: List<DownloadPack>): Boolean = missing.all { key(need, it) in declined }

    fun declining(need: ResourceNeed, missing: List<DownloadPack>): NeedMemory = copy(declined = declined + missing.map { key(need, it) })

    private fun key(need: ResourceNeed, pack: DownloadPack) = "${need.id}/${pack.id}"
}
