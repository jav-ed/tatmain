package com.example.quran.entries.home.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.overview.OverviewHeader
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.dua.DuaCatalog
import com.example.quran.core.dua.DuaLookup
import com.example.quran.core.model.QuranMetadata
import com.example.quran.feature.dua.DuaWords
import com.example.quran.feature.dua.categories.TodaysDuaCard
import com.example.quran.feature.dua.categories.TopicEntry
import com.example.quran.feature.dua.categories.TopicGlance
import com.example.quran.feature.dua.emblemOfTopic
import com.example.quran.feature.home.HomeWords

/**
 * The duas over the home, for a reader who put them on a slide: today's dua on the deep card of the first page and the nine topics as a square of medallions with their names, a way into each
 * topic's list. The button in the head leads to the whole section. It is the first page cut down to a glance (Project_Manag/Docs/Dua/Redesign/pages.md): one thing to read and nine ways in. Our own
 * words only (the names of the topics, the place of a dua), no text of the Quran. [epochDay] picks today's dua, the same dua as on the first page.
 */
@Composable
fun DuasOverview(catalog: DuaCatalog, metadata: QuranMetadata, epochDay: Long, onOpenDua: (duaId: String) -> Unit, onOpenTopic: (topicId: String) -> Unit) {
    val today = remember(catalog, epochDay) { DuaLookup.today(catalog.duas, epochDay) }
    val topics = remember(catalog) { catalog.categories.map { TopicEntry(it.id, it.title, catalog.inCategory(it.id).size, emblemOfTopic(it.id)) } }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        OverviewHeader(HomeWords.DUAS, DuaWords.headLine(catalog.duas.size))
        // The view is not a page that arrives: the card is simply there.
        TodaysDuaCard(today.title, DuaWords.sizeLine(today, metadata), arriving = false, onClick = { onOpenDua(today.id) })
        TopicGlance(topics, onOpenTopic)
    }
}
