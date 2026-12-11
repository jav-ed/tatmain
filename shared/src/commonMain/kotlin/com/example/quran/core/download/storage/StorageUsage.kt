package com.example.quran.core.download.storage

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.uniqueBytes

/**
 * What the reader's downloads take on the phone, split by kind. A file that two packs share is counted once, under the kind that comes first
 * in [AssetKind], so the kinds always add up to the real total. Every kind is in the result, with 0 for a kind the reader has nothing of.
 */
fun storageByKind(downloaded: List<DownloadPack>): Map<AssetKind, Long> {
    // Refuses two packs that disagree about one path, and is the total the split below must reach.
    val total = downloaded.uniqueBytes()
    val counted = mutableSetOf<String>()
    val byKind = AssetKind.entries.associateWith { kind ->
        var bytes = 0L
        for (pack in downloaded) if (pack.kind == kind) for (file in pack.files) if (counted.add(file.path)) bytes += file.bytes
        bytes
    }
    check(byKind.values.sum() == total) { "The storage split must add up to the unique bytes: split=$byKind, total=$total" }
    return byKind
}
