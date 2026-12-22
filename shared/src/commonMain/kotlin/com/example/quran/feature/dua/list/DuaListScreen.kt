package com.example.quran.feature.dua.list

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.example.quran.feature.dua.DuaBarTitle
import com.example.quran.feature.dua.DuaRow
import com.example.quran.feature.dua.DuaStage
import com.example.quran.feature.dua.DuaWords
import com.example.quran.feature.dua.emblemOfTopic
import com.example.quran.feature.dua.hits
import com.example.quran.feature.dua.stageTitleIsGone

/**
 * The page of one topic (Project_Manag/Docs/Dua/Redesign/pages.md): under the title a search of the names of its duas (only above [SEARCH_ABOVE] of them, where a list is long enough to need one), then the
 * stage with the topic's emblem, its name and how much it holds, then a row for each dua with its name and the line that says what it is. A word in the field replaces the stage and the rows with the
 * duas whose names hold it; the field stands where it is, as on the first page. It searches titles only and never the words of the Quran. The bar takes the topic's name once the stage has scrolled away.
 */
@Composable
fun DuaListScreen(catalog: DuaCatalog, metadata: QuranMetadata, categoryId: String, onOpen: (duaId: String) -> Unit, onBack: () -> Unit) {
    val topic = catalog.category(categoryId)
    val duas = remember(catalog, categoryId) { catalog.inCategory(categoryId) }
    val emblem = remember(categoryId) { emblemOfTopic(categoryId) }
    // What the reader typed stays through a turn of the phone and a trip into a dua and back.
    var query by rememberSaveable(categoryId) { mutableStateOf("") }
    val found = remember(duas, query) { if (query.isBlank()) null else DuaLookup.byTitle(duas, query) }
    val state = rememberLazyListState()
    var titleBottom by remember(categoryId) { mutableIntStateOf(0) }
    val nameShown by remember(state, found == null) { derivedStateOf { found != null || stageTitleIsGone(state.layoutInfo, titleBottom) } }
    val emblemPieces = remember(emblem) { emblemMark(emblem).pieces }
    val arriving = pageIsArriving(TopicDelays.settledAfter(duas.size, emblemPieces))
    LazyPageScaffold(
        onBack = onBack,
        // A search leaves no stage, so the bar says which topic is searched.
        barTitle = { bar -> DuaBarTitle(topic.title, nameShown, bar) },
        state = state,
        above = {
            if (duas.size > SEARCH_ABOVE) {
                SearchField(query, { query = it }, DuaWords.searchIn(topic.title), modifier = Modifier.padding(top = Spacing.s).riseIn(0, arriving))
            }
        },
    ) {
        if (found == null) browse(topic.title, duas, metadata, emblem, arriving, { titleBottom = it }, onOpen)
        else hits(found, metadata, topicOf = null, onOpen)
    }
}

/** A list of more duas than this has a search field: the five longest of the nine topics do, the four short ones are seen at a glance. */
private const val SEARCH_ABOVE = 8

// The page with an empty field: the stage and a row for every dua.
private fun LazyListScope.browse(
    title: String,
    duas: List<Dua>,
    metadata: QuranMetadata,
    emblem: EmblemKind,
    arriving: Boolean,
    onTitleBottom: (Int) -> Unit,
    onOpen: (String) -> Unit,
) {
    item(key = "stage") { DuaStage(emblem, topic = null, title, DuaWords.topicLine(duas), arriving, onTitleBottom, Modifier.padding(bottom = Spacing.s).riseIn(0, arriving)) }
    itemsIndexed(duas, key = { _, dua -> dua.id }) { index, dua ->
        Column(rowMotion().riseIn(TopicDelays.row(index), arriving)) {
            if (index > 0) HairlineDivider()
            DuaRow(dua.title, DuaWords.sizeLine(dua, metadata), onClick = { onOpen(dua.id) })
        }
    }
}

/**
 * When the parts of a topic's page arrive (Project_Manag/Docs/Dua/Redesign/emblems_And_Motion.md): the search field and the stage at once while the emblem draws itself on, then a row every 40 ms. Only the
 * first rows wait their turn: a row past the tenth comes with the tenth, because the rows of a long topic that lie below the screen when the page opens are not waited for.
 */
internal object TopicDelays {
    private const val ROWS_START = 60
    private const val ROW_STEP = 40
    private const val STAGGERED_ROWS = 10
    private const val SETTLE_MARGIN = 100

    fun row(index: Int) = ROWS_START + ROW_STEP * index.coerceAtMost(STAGGERED_ROWS - 1)

    /** The moment everything has arrived, when the page stops counting as arriving: the drawing of the emblem and the last row have both finished. */
    fun settledAfter(rows: Int, emblemPieces: Int): Int = maxOf(markDrawOnMillis(emblemPieces), row(rows - 1) + Motion.STANDARD_MILLIS) + SETTLE_MARGIN
}
