package com.example.quran.feature.dua

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.cards.stage.stage
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.EmblemOnGlass
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import kotlin.math.roundToInt

/**
 * What a page of the duas is about, in the middle of its stage: the emblem of the topic, large and in gold, the name in the serif voice and the [line] that says how much it holds. The page of a topic
 * and the page of a dua share it, so walking from one to the other stays in one place. [topic] is the topic's name (or "Today's dua") over the name of a dua, and null on the page of the topic itself, where it is the
 * [title]. The emblem draws itself on while the page is [arriving] and then wakes once. [onTitleBottom] reports where the name ends, so the bar can take it over once it has scrolled away
 * ([stageTitleIsGone]). [action] is what the reader can do with the whole dua (the Listen of a dua of several passages), or null.
 */
@Composable
internal fun DuaStage(
    emblem: EmblemKind,
    topic: String?,
    title: String,
    line: String,
    arriving: Boolean,
    onTitleBottom: (Int) -> Unit,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    val side = if (topic == null) TOPIC_EMBLEM else DUA_EMBLEM
    val radius = with(LocalDensity.current) { side.toPx() / 2 }
    val top = with(LocalDensity.current) { TOP.toPx() }
    Column(
        modifier.fillMaxWidth()
            .stage({ Offset(it.width / 2, top + radius) }, radius * RING_ROOM, wordsAt = Offset(0f, 1f))
            .padding(start = Spacing.l, end = Spacing.l, top = TOP, bottom = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The emblem is a picture and says nothing to a screen reader: the topic's name does.
        EmblemOnGlass(emblem, side, drawOn = arriving, wakeAfterDrawOn = true)
        Spacer(Modifier.height(Spacing.xl))
        if (topic != null) QuranText(topic, typography.label, Modifier.padding(bottom = Spacing.xs), color = colors.heroOrnament, textAlign = TextAlign.Center)
        Box(Modifier.onPlaced { onTitleBottom((top + it.positionInParent().y + it.size.height).roundToInt()) }) {
            NoWidowText(title, typography.title, Modifier.semantics { heading() }, textAlign = TextAlign.Center, color = colors.onHero)
        }
        DuaLine(line, typography.caption, Modifier.padding(top = Spacing.xs), color = colors.heroQuiet, textAlign = TextAlign.Center)
        if (action != null) Box(Modifier.padding(top = Spacing.l)) { action() }
    }
}

private val TOPIC_EMBLEM = 104.dp
private val DUA_EMBLEM = 72.dp
private val TOP = 32.dp
private const val RING_ROOM = 1.2f // a mark fills its square to the corners, a face does not

/**
 * The title of the bar of the page of a topic or of a dua: the section's name while the own name stands in the page, that name once it has scrolled away, so a reader far down a long dua still knows
 * which one it is. The two cross-fade quickly (at once with less motion). The name is set smaller than a page title and may take two lines, because most names are longer than a bar is wide; two
 * lines of this size are as high as the back button beside them, so the bar does not grow when the name arrives. [room] is the room the bar gives the title.
 */
@Composable
internal fun DuaBarTitle(name: String, nameShown: Boolean, room: Modifier) {
    val typography = QuranTheme.typography
    val nameStyle = remember(typography) { typography.entry.copy(fontSize = BAR_NAME_SIZE, lineHeight = BAR_NAME_LINE) }
    Crossfade(nameShown, room, animationSpec = motionSpec(Motion.QUICK_MILLIS), label = "bar title") { showName ->
        if (showName) QuranText(name, nameStyle, maxLines = 2, overflow = TextOverflow.Ellipsis) else QuranText(DuaWords.TITLE, typography.title)
    }
}

private val BAR_NAME_SIZE = 18.sp
private val BAR_NAME_LINE = 22.sp

/**
 * Whether the name on the stage (it ends at [titleBottom]) has scrolled out of sight above the list. False while nothing is laid out yet, so the bar never shows the name for a frame before the
 * page has been drawn; true when the stage is no longer in the list at all.
 */
internal fun stageTitleIsGone(info: LazyListLayoutInfo, titleBottom: Int): Boolean {
    val items = info.visibleItemsInfo
    if (items.isEmpty()) return false
    val stage = items.firstOrNull { it.index == STAGE_INDEX } ?: return true
    return stage.offset + titleBottom <= 0
}

/** The stage is the first item of the list, and the cards of the passages come after it, so a card's number is its index. */
internal const val STAGE_INDEX = 0
