package com.example.quran.feature.dua.categories

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.HAIRLINE
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.rows.MenuRow
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.ControlStyle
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

private class TileRow(val wide: Boolean, val tiles: List<IndexedValue<TopicEntry>>)

/**
 * The topics of the first page. With [columns] 1 (a large text size) they are rows, a medallion, the name and the count; otherwise tiles in rows of [columns], where on a phone (two columns)
 * the first topic is a wide tile of its own and in a wide window (three) the nine topics make a square of three by three. The tiles of a row take the height of the tallest, so a long name that wraps
 * does not leave its neighbour short. [arriving] is the page's arrival ([com.example.quran.core.design.motion.pageIsArriving]): the tiles come in one after the other while it lasts.
 */
internal fun LazyListScope.topicItems(topics: List<TopicEntry>, columns: Int, arriving: Boolean, onOpen: (topicId: String) -> Unit) {
    require(topics.isNotEmpty()) { "The first page of the duas has no topic to show" }
    if (columns == 1) {
        itemsIndexed(topics, key = { _, topic -> "topic-${topic.id}" }) { index, topic ->
            Column(Modifier.riseIn(FirstPageDelays.tile(index), arriving)) {
                if (index > 0) HairlineDivider()
                MenuRow(
                    topic.title,
                    DuaWords.count(topic.count),
                    onClick = { onOpen(topic.id) },
                    titleStyle = QuranTheme.typography.entry,
                    mark = { EmblemMedallion(topic.emblem, MEDALLION, behind = QuranTheme.colors.background) },
                )
            }
        }
        return
    }
    val wideFirst = columns == 2
    val indexed = topics.withIndex().toList()
    val rows = buildList {
        if (wideFirst) add(TileRow(true, indexed.take(1)))
        indexed.drop(if (wideFirst) 1 else 0).chunked(columns).forEach { add(TileRow(false, it)) }
    }
    items(rows, key = { row -> "tiles-${row.tiles.first().value.id}" }) { row ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).padding(bottom = Spacing.m), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            row.tiles.forEach { (index, topic) -> TopicTile(topic, index, row.wide, arriving, onOpen, Modifier.weight(1f).fillMaxHeight()) }
            // A short last row keeps its tiles as wide as the others.
            if (!row.wide) repeat(columns - row.tiles.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

// A tile is one target for a screen reader (the name and the count, merged), its emblem is decoration. Pressed, it shrinks a little and its border turns gold, in the time of a press.
@Composable
private fun TopicTile(topic: TopicEntry, index: Int, wide: Boolean, arriving: Boolean, onOpen: (String) -> Unit, modifier: Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // The emblem wakes when the tile is pressed (block Z-D15): each press is one run, and a press that comes while one is still running starts it again.
    var wakes by remember { mutableIntStateOf(0) }
    LaunchedEffect(pressed) { if (pressed) wakes++ }
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, motionSpec(Motion.QUICK_MILLIS))
    val border by animateColorAsState(if (pressed) colors.ornament else colors.divider, motionSpec(Motion.QUICK_MILLIS))
    Box(
        modifier
            .riseIn(FirstPageDelays.tile(index), arriving)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(ControlStyle.card)
            .background(colors.surface)
            .border(HAIRLINE, border, ControlStyle.card)
            .clickable(interactionSource = source, indication = null, role = Role.Button) { onOpen(topic.id) }
            .semantics(mergeDescendants = true) {},
    ) {
        val medallion: @Composable () -> Unit = { EmblemMedallion(topic.emblem, MEDALLION, behind = colors.surface, wake = wakes) }
        val words: @Composable () -> Unit = {
            Column {
                QuranText(topic.title, typography.entry)
                QuranText(DuaWords.count(topic.count), typography.caption, color = colors.textSecondary)
            }
        }
        if (wide) {
            Row(Modifier.padding(Spacing.l), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                medallion()
                words()
            }
        } else {
            Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                medallion()
                words()
            }
        }
    }
}

private val MEDALLION = 48.dp
private const val PRESSED_SCALE = 0.98f
