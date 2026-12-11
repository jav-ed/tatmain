package com.example.quran.feature.reader.actions.bars

import androidx.compose.runtime.saveable.Saver
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SavedPassage

/**
 * The run of ayat being chosen in the reader (feature P1). It starts at the ayah that was held ([anchor]) and ends at the last
 * ayah tapped ([end]), before or after the anchor. A run stays inside one surah, so a tap in another surah leaves it as it is.
 */
data class RangeSelection(val anchor: AyahRef, val end: AyahRef = anchor) {
    init {
        require(anchor.surah == end.surah) { "A chosen range stays inside one surah, not $anchor to $end" }
    }

    val first: AyahRef get() = minOf(anchor, end)

    val last: AyahRef get() = maxOf(anchor, end)

    val range: ClosedRange<AyahRef> get() = first..last

    val passage: SavedPassage get() = SavedPassage(first, last)

    /** The selection with [ref] as its other end, or null when [ref] is in another surah. */
    fun extendedTo(ref: AyahRef): RangeSelection? = if (ref.surah == anchor.surah) copy(end = ref) else null

    companion object {
        // Preserve a backwards choice's anchor as well as its ordered passage; only reference metadata enters saved state.
        val Saver = Saver<RangeSelection?, List<Int>>(
            save = { value -> value?.let { listOf(it.anchor.surah, it.anchor.ayah, it.end.ayah) } },
            restore = { values ->
                require(values.size == 3) { "A saved range selection needs surah, anchor and end; got ${values.size} values" }
                RangeSelection(AyahRef(values[0], values[1]), AyahRef(values[0], values[2]))
            },
        )
    }
}
