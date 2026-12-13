package com.example.quran.feature.reader.aids

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import com.example.quran.core.design.components.controls.seek.bar.rememberAyahWords
import com.example.quran.core.design.components.controls.seek.edge.EdgeSlider
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.SurahInfo
import com.example.quran.feature.reader.list.ReaderSections
import kotlinx.coroutines.launch

/**
 * The reader's edge slider over the ayat of [surah], the one the top bar names (owner, 2026-12-05: the quick scroll on the left is bounded by the surah, and shows the lens of the player bar while it is
 * held). The text follows the finger at once; [sections] says which list item an ayah is. While that surah is recited, [ayah] is the recited one and [onSeekRecitation] takes the recitation to the ayah
 * the finger lets go at: the list follows the recitation and would otherwise bring the text back from a place it only showed. Otherwise [ayah] is the one at the top of the text.
 */
@Composable
internal fun BoxScope.ReaderEdgeSlider(listState: LazyListState, sections: ReaderSections, surah: SurahInfo, ayah: Int, onSeekRecitation: ((Int) -> Unit)?, onMove: () -> Unit) {
    val scope = rememberCoroutineScope()
    val latestSections by rememberUpdatedState(sections)
    val latestSurah by rememberUpdatedState(surah)
    val latestSeekRecitation by rememberUpdatedState(onSeekRecitation)
    // The surah of the drag under way, taken when it begins: the slider's steps are fixed then too, so a step always means an ayah of this surah even when the text that follows shows the next one.
    val slid = remember { arrayOfNulls<SurahInfo>(1) }

    fun goTo(number: Int) {
        onMove()
        val ref = AyahRef(checkNotNull(slid[0]) { "The edge slider moved to ayah $number with no drag under way" }.number, number)
        val item = checkNotNull(latestSections.topItemFor(ref)) { "The edge slider was moved to $ref, which is not in the list of the reader (surahs ${latestSections.firstSurah} to ${latestSections.lastSurah})" }
        scope.launch { listState.scrollToItem(item) }
    }

    EdgeSlider(
        listState, ayah, 1, surah.ayahCount, rememberAyahWords(surah.ayahCount),
        onDrag = { dragged ->
            if (dragged == null) {
                slid[0] = null
            } else {
                if (slid[0] == null) slid[0] = latestSurah
                goTo(dragged)
            }
        },
        onSeek = { number ->
            // A screen reader's set-progress comes with no drag, so the surah is the one in view.
            if (slid[0] == null) slid[0] = latestSurah
            if (latestSeekRecitation != null && slid[0] == latestSurah) latestSeekRecitation?.invoke(number)
            goTo(number)
            slid[0] = null
        },
    )
}
