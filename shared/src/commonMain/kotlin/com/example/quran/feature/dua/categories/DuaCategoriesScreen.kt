package com.example.quran.feature.dua.categories

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.layout.padding
import com.example.quran.core.design.components.fields.SearchField
import com.example.quran.core.design.components.pages.LazyPageScaffold
import com.example.quran.core.design.components.pages.PageSectionHead
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.layout.isWideScreen
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.pageIsArriving
import com.example.quran.core.design.motion.riseIn
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.dua.Dua
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.core.dua.DuaLookup
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.dua.DuaWords
import com.example.quran.feature.dua.SavedDuas
import com.example.quran.feature.dua.emblemOfTopic
import com.example.quran.feature.dua.hits

/**
 * The first page of the duas section (Project_Manag/Docs/Dua/Redesign/pages.md): a search of the names of duas, today's dua on the card of the page, and the topics as tiles, with how many duas the
 * list holds at the foot. A word typed in the field replaces the page with the duas whose names hold it. The field searches titles only and never the words of the Quran. [epochDay] picks
 * today's dua, the same for everyone on the same day. Once the reader has saved a dua ([saved]), "Your duas" stands between today's dua and Browse (block Z-D14); with nothing saved it is not there.
 */
@Composable
fun DuaCategoriesScreen(
    catalog: DuaCatalog,
    metadata: QuranMetadata,
    epochDay: Long,
    saved: SavedDuas,
    onOpenDua: (duaId: String) -> Unit,
    onOpenTopic: (topicId: String) -> Unit,
    onBack: () -> Unit,
) {
    // What the reader typed stays through a turn of the phone and a trip into a dua and back.
    var query by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val topics = remember(catalog) { catalog.categories.map { TopicEntry(it.id, it.title, catalog.inCategory(it.id).size, emblemOfTopic(it.id)) } }
    val found = remember(catalog, query) { if (query.isBlank()) null else DuaLookup.byTitle(catalog.duas, query) }
    // The saved duas that this list holds, the newest first: an id of another list (it came in a backup) stays saved and is not shown. "Show all" is the reader's own state and stays through a turn of the phone.
    val byId = remember(catalog) { catalog.duas.associateBy { it.id } }
    val yours = remember(byId, saved.ids) { saved.ids.mapNotNull(byId::get) }
    var showAllYours by rememberSaveable { mutableStateOf(false) }
    // One column of rows at a large text size, three columns of tiles in a wide window, two on a phone.
    val columns = if (isLargeText()) 1 else if (isWideScreen()) 3 else 2
    val arriving = pageIsArriving(FirstPageDelays.settledAfter(topics.size))
    LazyPageScaffold(
        title = DuaWords.TITLE,
        onBack = onBack,
        // The field stands a little under the line of the header, as the other fields of the app stand under a title.
        above = { SearchField(query, { query = it }, DuaWords.SEARCH_HINT, onGo = { focus.clearFocus() }, modifier = Modifier.padding(top = Spacing.s).riseIn(0, arriving)) },
    ) {
        val topicOf = { dua: Dua -> catalog.category(dua.categoryId).title }
        if (found == null) {
            val yoursSection: LazyListScope.() -> Unit = { yourDuas(yours, metadata, topicOf, showAllYours, { showAllYours = it }, onOpenDua) }
            browse(DuaLookup.today(catalog.duas, epochDay), yoursSection, metadata, topics, columns, catalog.duas.size, arriving, onOpenDua, onOpenTopic)
        } else hits(found, metadata, topicOf, onOpenDua)
    }
}

/**
 * When the parts of the first page arrive: the search field at once, the card 60 ms later, then a tile every 45 ms (Project_Manag/Docs/Dua/Redesign/emblems_And_Motion.md). The emblems come with their
 * tile and do not draw on: nine drawings at once would be busy, and an emblem draws on where it stands alone (the empty state of a search).
 */
internal object FirstPageDelays {
    const val CARD = 60
    private const val TILE_STEP = 45
    private const val SETTLE_MARGIN = 100

    fun tile(index: Int) = CARD + TILE_STEP * (index + 1)

    /** The moment the last of [topics] tiles has arrived, which is when the page stops counting as arriving. */
    fun settledAfter(topics: Int) = tile(topics - 1) + Motion.STANDARD_MILLIS + SETTLE_MARGIN
}

// The page with an empty field: today's dua, what the reader saved (nothing at all when nothing is saved), the topics under "Browse", and the line that says how many duas there are.
private fun LazyListScope.browse(
    today: Dua,
    yoursSection: LazyListScope.() -> Unit,
    metadata: QuranMetadata,
    topics: List<TopicEntry>,
    columns: Int,
    total: Int,
    arriving: Boolean,
    onOpenDua: (String) -> Unit,
    onOpenTopic: (String) -> Unit,
) {
    item(key = "today") { TodaysDuaCard(today.title, DuaWords.sizeLine(today, metadata), arriving, onClick = { onOpenDua(today.id) }) }
    yoursSection()
    item(key = "browse") { PageSectionHead(DuaWords.BROWSE, Modifier.padding(top = Spacing.xl, bottom = Spacing.s)) }
    topicItems(topics, columns, arriving, onOpenTopic)
    item(key = "caption") {
        QuranText(DuaWords.caption(total), QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, modifier = Modifier.padding(top = Spacing.m))
    }
}
