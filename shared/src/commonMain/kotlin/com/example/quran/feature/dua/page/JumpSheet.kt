package com.example.quran.feature.dua.page

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.RingNumeral
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.controls.IconSymbolButton
import com.example.quran.core.design.components.pages.SheetSurface
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.icons.LucideIcon
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SavedPassage
import com.example.quran.feature.dua.DuaLine
import com.example.quran.feature.dua.DuaWords

/**
 * The sheet that opens from the pill of a long dua: a row for every passage with its number and its place, the passage the reader is at marked, and a tap on a row calls [onJump] with that passage's number
 * (the page then closes the sheet and scrolls to its card). The list opens near the passage the reader is at, so a dua of twenty-two passages does not start at its top each time. It is no higher than
 * [maxHeight] and keeps its heading in place while the rows scroll.
 */
@Composable
internal fun JumpSheet(passages: List<SavedPassage>, metadata: QuranMetadata, current: Int, maxHeight: Dp, onJump: (number: Int) -> Unit, onClose: () -> Unit) {
    val list = rememberLazyListState(initialFirstVisibleItemIndex = (current - 1 - ROWS_ABOVE_CURRENT).coerceAtLeast(0))
    SheetSurface(maxHeight = maxHeight, scrolls = false) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            QuranText(DuaWords.JUMP_TO_PASSAGE, QuranTheme.typography.title, Modifier.weight(1f))
            IconSymbolButton(LucideIcons.X, DuaWords.CLOSE_PASSAGES, onClose)
        }
        LazyColumn(state = list, modifier = Modifier.fillMaxWidth()) {
            itemsIndexed(passages, key = { index, _ -> index }) { index, passage ->
                if (index > 0) HairlineDivider()
                JumpRow(index + 1, DuaWords.passagePlace(passage, metadata), here = index + 1 == current, onClick = { onJump(index + 1) })
            }
        }
    }
}

// Rows that stay in view above the passage the reader is at when the sheet opens, so the reader sees where it stands among its neighbours.
private const val ROWS_ABOVE_CURRENT = 2

@Composable
private fun JumpRow(number: Int, place: String, here: Boolean, onClick: () -> Unit) {
    val colors = QuranTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = ROW_HEIGHT).clip(RoundedCornerShape(12.dp)).background(if (here) colors.highlight else Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick).semantics(mergeDescendants = true) { selected = here }.padding(horizontal = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        RingNumeral(number.toString())
        DuaLine(place, QuranTheme.typography.body, Modifier.weight(1f), color = colors.text)
        // The passage the reader is at is marked in gold, the colour the page keeps for where the eye should go.
        if (here) LucideIcon(LucideIcons.Check, colors.ornament, size = 20.dp)
    }
}

// A row to touch is at least 56 dp high, as the actions of a passage are.
private val ROW_HEIGHT = 56.dp
