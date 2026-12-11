package com.example.quran.feature.dua.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.emblemMark
import com.example.quran.core.design.marks.markDrawOnMillis
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.pageIsArriving
import com.example.quran.core.design.motion.riseIn
import com.example.quran.core.design.motion.rowMotion
import com.example.quran.core.dua.Dua
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.core.dua.DuaLookup
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.dua.DuaRow
import com.example.quran.feature.dua.DuaWords
import com.example.quran.feature.dua.emblemOfTopic
import com.example.quran.feature.dua.hits

/**
 * The page of one topic (Project_Manag/Docs/Dua/Redesign/pages.md): under the title a search of the names of its duas (only above [SEARCH_ABOVE] of them, where a list is long enough to need one), then the
 * header with the topic's emblem, how many duas it holds and how much of the Quran they hold, then a row for each dua with its name and the line that says what it is. A short topic leaves the lower part of
 * the screen empty and its emblem rests there ([RestingEmblem]). A word in the field replaces the header and the rows with the duas whose names hold it; the field stands where it is, as on the first page.
 * It searches titles only and never the words of the Quran.
 */
@Composable
fun DuaListScreen(catalog: DuaCatalog, metadata: QuranMetadata, categoryId: String, onOpen: (duaId: String) -> Unit, onBack: () -> Unit) {
    val topic = catalog.category(categoryId)
    val duas = remember(catalog, categoryId) { catalog.inCategory(categoryId) }
    val emblem = remember(categoryId) { emblemOfTopic(categoryId) }
    // What the reader typed stays through a turn of the phone and a trip into a dua and back.
    var query by rememberSaveable(categoryId) { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val found = remember(duas, query) { if (query.isBlank()) null else DuaLookup.byTitle(duas, query) }
    val state = rememberLazyListState()
    // Read in the foot only, so the page does not compose again each time the list is scrolled.
    val room = remember(state) { derivedStateOf { restingRoom(state.layoutInfo) } }
    val emblemParts = remember(emblem) { emblemMark(emblem).parts.size }
    val arriving = pageIsArriving(TopicDelays.settledAfter(duas.size, emblemParts))
    LazyPageScaffold(
        title = topic.title,
        onBack = onBack,
        state = state,
        above = {
            if (duas.size > SEARCH_ABOVE) {
                SearchField(query, { query = it }, DuaWords.searchIn(topic.title), onGo = { focus.clearFocus() }, modifier = Modifier.padding(top = Spacing.s).riseIn(0, arriving))
            }
        },
    ) {
        if (found == null) browse(duas, metadata, emblem, room, arriving, onOpen)
        else hits(found, metadata, topicOf = null, onOpen)
    }
}

/** A list of more duas than this has a search field: the five longest of the nine topics do, the four short ones are seen at a glance. */
private const val SEARCH_ABOVE = 8

// The page with an empty field: the header, a row for every dua, and the foot where the emblem rests when the rows leave room for it.
private fun LazyListScope.browse(duas: List<Dua>, metadata: QuranMetadata, emblem: EmblemKind, room: State<Int>, arriving: Boolean, onOpen: (String) -> Unit) {
    item(key = "header") { TopicHeader(emblem, duas.size, DuaWords.topicSize(duas), arriving) }
    itemsIndexed(duas, key = { _, dua -> dua.id }) { index, dua ->
        Column(rowMotion().riseIn(TopicDelays.row(index), arriving)) {
            HairlineDivider()
            DuaRow(dua.title, DuaWords.sizeLine(dua, metadata), onClick = { onOpen(dua.id) })
        }
    }
    item(key = REST_KEY) { RestingEmblem(emblem, room.value, arriving, TopicDelays.rest(duas.size)) }
}

/**
 * When the parts of a topic's page arrive (Project_Manag/Docs/Dua/Redesign/emblems_And_Motion.md): the search field at once while the emblem of the header draws itself on, then a row every 40 ms, and, for a
 * short topic, the resting emblem 500 ms after the last row. Only the first rows wait their turn: a row past the tenth comes with the tenth, because the rows of a long topic that lie below the screen
 * when the page opens are not waited for.
 */
internal object TopicDelays {
    private const val ROWS_START = 60
    private const val ROW_STEP = 40
    private const val STAGGERED_ROWS = 10
    private const val REST_WAIT = 500

    // A topic with more duas than this fills any screen of a phone or a tablet, so its emblem never rests and the page need not wait for it.
    private const val REST_BELOW_ROWS = 16
    private const val SETTLE_MARGIN = 100

    fun row(index: Int) = ROWS_START + ROW_STEP * index.coerceAtMost(STAGGERED_ROWS - 1)

    /** When the emblem of a topic of [rows] duas begins to fade in: [REST_WAIT] after its last row has come in. */
    fun rest(rows: Int) = row(rows - 1) + Motion.STANDARD_MILLIS + REST_WAIT

    /** The moment everything has arrived, when the page stops counting as arriving: the drawing of the header's emblem, the last row and, for a short topic, the resting emblem have all finished. */
    fun settledAfter(rows: Int, emblemParts: Int): Int {
        val rowsDone = row(rows - 1) + Motion.STANDARD_MILLIS
        val restDone = if (rows <= REST_BELOW_ROWS) rest(rows) + Motion.SLOW_MILLIS else 0
        return maxOf(markDrawOnMillis(emblemParts), rowsDone, restDone) + SETTLE_MARGIN
    }
}
