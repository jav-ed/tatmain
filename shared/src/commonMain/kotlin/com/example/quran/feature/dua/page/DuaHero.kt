package com.example.quran.feature.dua.page

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.EmblemMedallion
import com.example.quran.core.design.motion.Motion
import com.example.quran.core.design.motion.motionSpec
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaLine
import com.example.quran.feature.dua.DuaWords

/**
 * The head of the page of a dua: the topic's emblem in a medallion with the topic's name in gold beside it, the dua's name large in the serif voice and, under them, the line that says what the dua is (its
 * place for one passage, how much it holds for several). The emblem never stands without the name: an icon always has a word, and the drawn marks are learnt by the word first. It draws itself on while the
 * page is [arriving]. [onTitleHeight] reports how tall the topic and the name are together, so the bar can take the name over once they have scrolled away ([heroTitleIsGone]). [action] is what
 * the reader can do with the whole dua, under the line (the Listen of a dua of several passages), or null.
 */
@Composable
internal fun DuaHero(
    emblem: EmblemKind,
    topic: String,
    title: String,
    line: String,
    arriving: Boolean,
    onTitleHeight: (Int) -> Unit,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    Column(modifier.fillMaxWidth().padding(bottom = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Column(Modifier.onSizeChanged { onTitleHeight(it.height) }, verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            // The emblem is a picture and says nothing to a screen reader: the topic's name beside it does.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                // Standing alone, the emblem wakes once when it has drawn itself on (block Z-D15).
                EmblemMedallion(emblem, MEDALLION, behind = colors.background, drawOn = arriving, wakeAfterDrawOn = true)
                QuranText(topic, typography.label, color = colors.ornamentText)
            }
            NoWidowText(title, typography.title, Modifier.semantics { heading() })
        }
        DuaLine(line, typography.caption)
        action?.invoke()
    }
}

// Smaller than the 56 dp mark that heads a topic's page: here the emblem is the kicker of the name, not the page's own mark.
private val MEDALLION = 44.dp

/**
 * The title of the bar of the page of a dua: the section's name while the dua's own name stands in the page, the dua's name once it has scrolled away, so a reader far down a long dua still knows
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
 * Whether the topic and the name of the hero ([titleHeight] tall) have scrolled out of sight above the list. False while nothing is laid out yet, so the bar never shows the name for a frame before the
 * page has been drawn; true when the hero is no longer in the list at all.
 */
internal fun heroTitleIsGone(info: LazyListLayoutInfo, titleHeight: Int): Boolean {
    val items = info.visibleItemsInfo
    if (items.isEmpty()) return false
    val hero = items.firstOrNull { it.index == HERO_INDEX } ?: return true
    return hero.offset + titleHeight <= 0
}

/** The hero is the first item of the list, and the cards of the passages come after it, so a card's number is its index. */
internal const val HERO_INDEX = 0
