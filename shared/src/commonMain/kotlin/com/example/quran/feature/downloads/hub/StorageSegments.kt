package com.example.quran.feature.downloads.hub

import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.language.words.DownloadsPageText

/** How a part of the storage bar is colored: the two largest kinds get their own color, whatever is left shares the quiet one. */
internal enum class SegmentTone { Main, Second, Rest }

internal class StorageSegment(val name: String, val bytes: Long, val tone: SegmentTone)

/**
 * The parts of the storage bar, largest first. The two kinds that take the most room are named; what is left is "Everything else", unless
 * it is one kind, which is then named instead of hidden in a heap. A kind with nothing downloaded has no part.
 */
internal fun storageSegments(byKind: Map<AssetKind, Long>): List<StorageSegment> {
    val used = byKind.filterValues { it > 0 }.entries.sortedByDescending { it.value }
    val named = used.take(NAMED_PARTS)
    val rest = used.drop(NAMED_PARTS)
    val tones = listOf(SegmentTone.Main, SegmentTone.Second)
    val parts = named.mapIndexed { index, entry -> StorageSegment(entry.key.plural, entry.value, tones[index]) }
    return when (rest.size) {
        0 -> parts
        1 -> parts + StorageSegment(rest.single().key.plural, rest.single().value, SegmentTone.Rest)
        else -> parts + StorageSegment(DownloadsPageText.everythingElse, rest.sumOf { it.value }, SegmentTone.Rest)
    }
}

private const val NAMED_PARTS = 2
