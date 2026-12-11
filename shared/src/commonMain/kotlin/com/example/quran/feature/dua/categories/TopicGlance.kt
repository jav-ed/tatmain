package com.example.quran.feature.dua.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.marks.emblems.EmblemMedallion
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaWords

/**
 * The topics for a glance, on the slide of the home: the medallion of each topic over its name, three to a row (two at a large text size), so the nine topics make a square and the slide does not scroll
 * sideways, because the slides of the home are swiped sideways. A tap opens the topic's list. It is the first page's tiles ([topicItems]) cut down to what a glance needs: no count, no border, no
 * press animation; the count is still told to a screen reader with the name. A cell of a row takes the height of the tallest, so a long name that wraps does not leave its neighbour short.
 */
@Composable
internal fun TopicGlance(topics: List<TopicEntry>, onOpen: (topicId: String) -> Unit, modifier: Modifier = Modifier) {
    require(topics.isNotEmpty()) { "The slide of the duas has no topic to show" }
    val columns = if (isLargeText()) LARGE_TEXT_COLUMNS else COLUMNS
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        topics.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                row.forEach { topic -> GlanceCell(topic, onOpen, Modifier.weight(1f).fillMaxHeight()) }
                // A short last row keeps its cells as wide as the others.
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun GlanceCell(topic: TopicEntry, onOpen: (String) -> Unit, modifier: Modifier) {
    val told = "${topic.title}, ${DuaWords.count(topic.count)}"
    Column(
        modifier
            .clip(CELL_SHAPE)
            .clickable(role = Role.Button) { onOpen(topic.id) }
            .semantics(mergeDescendants = true) { contentDescription = told }
            .padding(vertical = Spacing.s, horizontal = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        EmblemMedallion(topic.emblem, MEDALLION, behind = QuranTheme.colors.surface)
        QuranText(topic.title, QuranTheme.typography.caption, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = Spacing.xs))
    }
}

private const val COLUMNS = 3
private const val LARGE_TEXT_COLUMNS = 2
private val MEDALLION = 44.dp
private val CELL_SHAPE = RoundedCornerShape(14.dp)
