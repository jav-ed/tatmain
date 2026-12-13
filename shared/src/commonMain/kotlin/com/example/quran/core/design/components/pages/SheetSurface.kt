package com.example.quran.core.design.components.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The paper of a sheet that rises from the bottom inside a [SheetHost]: as wide as the reading column allows, rounded at the top, on the surface, as high as its content needs and no higher than
 * [maxHeight] (the height of the sheet itself, the navigation bar comes under it), and scrolling when it is taller than what the screen leaves. A sheet that scrolls only a part of itself (the player
 * keeps its tabs in place) says `scrolls = false`, and a sheet in which the reader writes rises above the keyboard with [avoidKeyboard]. What stands in it is [verticalArrangement] apart.
 *
 * The room above the first line is [SHEET_TOP], not the 16 dp of the sides: the grip of [SheetHost] is 4 dp tall and 6 dp from the top edge, so it ends at 10 dp, and a title that began at 16 dp had its first
 * ink 7 dp under the grip (measured in the pictures of the ayah sheet, 2026-10-22). From 24 dp the first ink is 15 dp under the grip, about the room the sheet keeps at its sides.
 */
@Composable
fun SheetSurface(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(Spacing.s),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    maxHeight: Dp = Dp.Unspecified,
    scrolls: Boolean = true,
    /** False leaves the sides, the top and the foot to the content, for a sheet whose first piece reaches to its edges (the band behind the head of the player). */
    padded: Boolean = true,
    avoidKeyboard: Boolean = false,
    foot: FootAction? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    val paper = modifier
        .widthIn(max = Spacing.readingColumn)
        .fillMaxWidth()
        .clip(RoundedCornerShape(topStart = CORNER, topEnd = CORNER))
        .background(QuranTheme.colors.surface)
        // The edge of the sheet is a hairline on the raised paper: at night, where the dim layer hides the step in tone, the line says where the sheet begins.
        .then(QuranTheme.parts.sheetEdge(RoundedCornerShape(topStart = CORNER, topEnd = CORNER)))
        // A tap on the sheet itself must not fall through to the dim layer behind it, which closes the sheet.
        .clickable(enabled = false, onClick = {})
        // The sheet of a field rises above the keyboard, so the field being written in stays in view.
        .then(if (avoidKeyboard) Modifier.imePadding() else Modifier)
    // The content scrolls; with a foot it scrolls above the foot, which stays and runs under the navigation bar.
    val inner = Modifier
        .heightIn(max = maxHeight)
        .then(if (scrolls) Modifier.verticalScroll(scroll) else Modifier)
        .then(if (padded) Modifier.padding(start = SHEET_SIDES, top = SHEET_TOP, end = SHEET_SIDES, bottom = Spacing.l) else Modifier)
    if (foot == null) {
        Column(paper.navigationBarsPadding().then(inner), verticalArrangement, horizontalAlignment, content)
    } else {
        Column(paper) {
            Column(Modifier.fillMaxWidth().weight(1f, fill = false).then(inner), verticalArrangement, horizontalAlignment, content)
            SheetFoot(foot)
        }
    }
}

private val CORNER = 24.dp
// Public so a band that fills the sheet to its edges (SceneBand behind the head of the player) can reach over them.
val SHEET_TOP = Spacing.xl
val SHEET_SIDES = Spacing.l
