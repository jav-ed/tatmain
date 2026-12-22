package com.example.quran.feature.dua.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.cards.stage.STAGE_SHAPE
import com.example.quran.core.design.components.cards.stage.stage
import com.example.quran.core.design.components.text.NoWidowText
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.IconSize
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.layout.isLargeText
import com.example.quran.core.design.marks.emblems.EmblemKind
import com.example.quran.core.design.marks.emblems.EmblemOnGlass
import com.example.quran.core.design.motion.riseIn
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.dua.DuaLine
import com.example.quran.feature.dua.DuaStage
import com.example.quran.feature.dua.DuaWords

/**
 * Today's dua on the stage of the page: the [emblem] of its topic, the eyebrow, the title and the [line] that says where it comes from. It names the dua and shows never a text of the Quran; the dua
 * itself opens on a tap. Which dua is today's is decided by `DuaLookup.today`.
 */
@Composable
internal fun TodaysDuaCard(emblem: EmblemKind, title: String, line: String, arriving: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = QuranTheme.colors
    val typography = QuranTheme.typography
    if (isLargeText()) {
        // Beside the emblem a long word of a title would be cut in two, so the title gets the whole width under it.
        val whole = modifier.riseIn(FirstPageDelays.CARD, arriving).clip(STAGE_SHAPE).clickable(role = Role.Button, onClick = onClick).semantics(mergeDescendants = true) {}
        return DuaStage(emblem, DuaWords.TODAYS, title, line, arriving, onTitleBottom = {}, whole)
    }
    val radius = with(LocalDensity.current) { EMBLEM.toPx() / 2 }
    val start = with(LocalDensity.current) { Spacing.xl.toPx() } + radius
    Row(
        modifier
            .riseIn(FirstPageDelays.CARD, arriving)
            .fillMaxWidth()
            .stage({ Offset(start, it.height / 2) }, radius * RING_ROOM, wordsAt = Offset(1f, 0f))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .heightIn(min = HEIGHT)
            .padding(start = Spacing.xl, end = Spacing.l, top = Spacing.m, bottom = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xxl),
    ) {
        EmblemOnGlass(emblem, EMBLEM, drawOn = arriving, wakeAfterDrawOn = true)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                QuranText(DuaWords.TODAYS, typography.label, color = colors.heroOrnament)
                LucideIcon(LucideIcons.ChevronRight, colors.heroOrnament, size = IconSize.small)
            }
            NoWidowText(title, typography.barTitle, color = colors.onHero)
            DuaLine(line, typography.caption, color = colors.heroQuiet)
        }
    }
}

private val EMBLEM = 64.dp
private const val RING_ROOM = 1.2f // a mark fills its square to the corners, a face does not
private val HEIGHT = 124.dp
