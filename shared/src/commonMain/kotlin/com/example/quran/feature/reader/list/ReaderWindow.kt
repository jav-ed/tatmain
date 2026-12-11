package com.example.quran.feature.reader.list

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata

/** The next layout must retain this index/offset after the new item provider is composed. No text or measured row height is stored. */
internal data class ReaderAnchor(val index: Int, val offset: Int)

/** One owner for the loaded window and an unapplied prepend anchor. Both survive a save between composition and measurement. */
internal class ReaderWindowState(initial: ReaderSections, anchor: ReaderAnchor? = null) {
    init {
        require(anchor == null || (anchor.index in 0 until initial.itemCount && anchor.offset >= 0)) {
            "A restored reader anchor must lie inside its ${initial.itemCount} items with a non-negative offset, got $anchor"
        }
    }

    var sections by mutableStateOf(initial)
        private set
    var pendingAnchor by mutableStateOf(anchor)
        private set

    // Derive from the owned window: a playback effect holding an older snapshot must never remove a newly prepended prefix.
    fun extend(surah: Int) { sections = sections.reaching(surah) }

    fun prepend(first: Int, offset: Int) {
        check(pendingAnchor == null) { "A reader prepend is still waiting for its layout anchor" }
        val earlier = sections.withPrevious()
        val inserted = earlier.itemCount - sections.itemCount
        Snapshot.withMutableSnapshot {
            sections = earlier
            pendingAnchor = ReaderAnchor(first + inserted, offset)
        }
    }

    // Called by a SideEffect AFTER ReaderList composes the expanded item provider. Requesting earlier can clamp to the old last item.
    fun applyAnchor(listState: LazyListState) {
        val anchor = pendingAnchor ?: return
        listState.requestScrollToItem(anchor.index, anchor.offset)
        pendingAnchor = null
    }
}

/** Both edges are saved with the list position, so restoration interprets the saved index in the same window. No text is copied. */
@Composable
internal fun rememberReaderWindow(metadata: QuranMetadata, openedSurah: Int): ReaderWindowState {
    val saver = remember(metadata) {
        listSaver<ReaderWindowState, Int>(
            save = { listOf(it.sections.firstSurah, it.sections.loaded, it.pendingAnchor?.index ?: NO_ANCHOR, it.pendingAnchor?.offset ?: 0) },
            restore = {
                require(it.size == 4 && it[2] >= NO_ANCHOR && it[3] >= 0) { "Invalid saved reader window: expected first/count/anchor-index/offset, got $it" }
                ReaderWindowState(ReaderSections(metadata, it[0], it[1]), if (it[2] == NO_ANCHOR) null else ReaderAnchor(it[2], it[3]))
            },
        )
    }
    return rememberSaveable(openedSurah, saver = saver) { ReaderWindowState(ReaderSections(metadata, openedSurah, 1)) }
}

/** The measured stable key names the visible place even while a new window and its requested index await remeasurement. */
internal fun ReaderSections.visibleRef(listState: LazyListState): AyahRef =
    listState.layoutInfo.visibleItemsInfo.firstOrNull()?.let { refAtKey(it.key) }
        // Before the first layout there is no measured key; the validated initial/saved index is the actual opening position.
        ?: refAt(listState.firstVisibleItemIndex)

private data class EdgePosition(
    val sections: ReaderSections,
    val first: Int,
    val offset: Int,
    val last: Int,
    val measuredCount: Int,
    val scrolling: Boolean,
    val anchoring: Boolean,
)

/** Extend by one surah near either edge. A short surah can leave an edge visible, so both the window and the layout are observed. */
@Composable
internal fun LoadReaderEdges(listState: LazyListState, windowState: ReaderWindowState) {
    val current by rememberUpdatedState(windowState)
    LaunchedEffect(listState) {
        snapshotFlow {
            val layout = listState.layoutInfo
            EdgePosition(current.sections, listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset,
                layout.visibleItemsInfo.lastOrNull()?.index ?: -1, layout.totalItemsCount, listState.isScrollInProgress, current.pendingAnchor != null)
        }.collect { edge ->
            val window = edge.sections
            // A requested position can be ahead of the last measured layout for one frame: never extend from that mixed state.
            if (edge.anchoring || edge.last < 0 || edge.measuredCount != window.itemCount) return@collect
            if (window.hasPrevious && edge.first < LOAD_NEAR_ITEMS && !edge.scrolling) {
                // requestScrollToItem preserves the exact offset on the next measure, even for a 287-item prepend. It cancels a scroll,
                // so prepare only after the finger/fling has stopped. ReaderList applies it after composing the new provider.
                current.prepend(edge.first, edge.offset)
            } else if (window.hasMore && edge.last >= window.itemCount - LOAD_NEAR_ITEMS) {
                current.extend(window.lastSurah + 1)
            }
        }
    }
}

// Six items preload the neighboring surah while keeping the entire Quran out of the initial list.
private const val LOAD_NEAR_ITEMS = 6
private const val NO_ANCHOR = -1
