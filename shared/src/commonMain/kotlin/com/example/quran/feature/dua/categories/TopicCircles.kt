package com.example.quran.feature.dua.categories

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.EmblemMedallion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.motion.riseIn
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaWords

/** One topic of the list as the first page shows it: its name, how many duas it holds and the emblem that tells it apart. */
internal class TopicEntry(val id: String, val title: String, val count: Int, val emblem: EmblemKind)

/**
 * The topics of the first page: circles, three to a line, so the nine are seen at a glance without a scroll. With [asRows] (a large text size) each is a row, the emblem, the name and the count.
 * [arriving] is the page's arrival ([com.example.quran.core.design.motion.pageIsArriving]): the topics come in one after the other.
 */
internal fun LazyListScope.topicItems(topics: List<TopicEntry>, asRows: Boolean, arriving: Boolean, onOpen: (topicId: String) -> Unit) {
    require(topics.isNotEmpty()) { "The first page of the duas has no topic to show" }
    if (asRows) {
        itemsIndexed(topics, key = { _, topic -> "topic-${topic.id}" }) { index, topic ->
            Column(Modifier.riseIn(FirstPageDelays.topic(index), arriving)) {
                if (index > 0) HairlineDivider()
                MenuRow(
                    topic.title,
                    DuaWords.count(topic.count),
                    onClick = { onOpen(topic.id) },
                    titleStyle = QuranTheme.typography.entry,
                    mark = { EmblemMedallion(topic.emblem, IN_ROW) },
                )
            }
        }
        return
    }
    items(topics.withIndex().chunked(COLUMNS), key = { line -> "topics-${line.first().value.id}" }) { line ->
        Row(Modifier.fillMaxWidth().padding(bottom = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            line.forEach { (index, topic) -> Topic(topic, { onOpen(topic.id) }, Modifier.weight(1f).riseIn(FirstPageDelays.topic(index), arriving)) }
            // A short last line keeps the empty places, so the circles stand under each other.
            repeat(COLUMNS - line.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

// One target for a screen reader (the name and the count, merged); its emblem is decoration. Pressed, the circle gives way a little and the emblem wakes (block Z-D15), no ripple.
@Composable
private fun Topic(topic: TopicEntry, onOpen: () -> Unit, modifier: Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // Each press is one run, and a press that comes while one is still running starts it again.
    var wakes by remember { mutableIntStateOf(0) }
    LaunchedEffect(pressed) { if (pressed) wakes++ }
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, motionSpec(Motion.QUICK_MILLIS))
    Column(
        modifier.clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onOpen).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmblemMedallion(topic.emblem, CIRCLE, Modifier.graphicsLayer { scaleX = scale; scaleY = scale }, wake = wakes)
        QuranText(topic.title, QuranTheme.typography.label, Modifier.padding(top = Spacing.s), textAlign = TextAlign.Center)
        QuranText(DuaWords.count(topic.count), QuranTheme.typography.caption, color = QuranTheme.colors.textSecondary, textAlign = TextAlign.Center)
    }
}

private const val COLUMNS = 3
private val CIRCLE = 88.dp
private val IN_ROW = 52.dp
private const val PRESSED_SCALE = 0.95f
