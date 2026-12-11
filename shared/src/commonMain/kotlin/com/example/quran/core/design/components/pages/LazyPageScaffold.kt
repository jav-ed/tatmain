package com.example.quran.core.design.components.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The frame of a page whose body is a long list (every pack of a kind, later the surahs of a reciter): the same back button, title and
 * reading column as [PageScaffold], with a lazy list below so only the rows in view are built.
 * The list stands [sidePadding] from the sides, the page margin like in [PageScaffold]. A list of [com.example.quran.core.design.components.rows.places.PlaceRow]s passes 0: those
 * rows carry the margin themselves (their press wash reaches the edges, as on the All surahs page) and an item that is not a row puts the margin on itself.
 */
@Composable
fun LazyPageScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    /** One or two icon buttons at the end of the top line, as in [PageScaffold]. */
    actions: @Composable RowScope.() -> Unit = {},
    /** What stays in place above the list while it scrolls: the month and the heads of the columns of a table, the one thing a reader must see on every row of it. */
    above: @Composable ColumnScope.() -> Unit = {},
    /** The space between the fixed part (or the title) and the first row, for a list whose first row has a line of its own. */
    listTopPadding: Dp = Spacing.l,
    sidePadding: Dp = Spacing.pageSide,
    /** What stays at the foot of the page under the list (the bar that says what is chosen and gets it), inside the reading column. The list takes the room that is left. */
    bottomBar: @Composable ColumnScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) = LazyPageScaffold(onBack, { room -> QuranText(title, QuranTheme.typography.title, modifier = room) }, modifier, state, actions, above, listTopPadding, sidePadding, bottomBar, content)

/** The same frame with the title of the bar as a slot ([PageHeader]), for a page whose bar changes as the list scrolls. */
@Composable
fun LazyPageScaffold(
    onBack: () -> Unit,
    barTitle: @Composable (room: Modifier) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    actions: @Composable RowScope.() -> Unit = {},
    above: @Composable ColumnScope.() -> Unit = {},
    listTopPadding: Dp = Spacing.l,
    sidePadding: Dp = Spacing.pageSide,
    bottomBar: @Composable ColumnScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize().background(QuranTheme.colors.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize()) {
            PageHeader(onBack, actions, barTitle)
            Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.pageSide), content = above)
            LazyColumn(state = state, modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(start = sidePadding, top = listTopPadding, end = sidePadding, bottom = Spacing.l), content = content)
            bottomBar()
        }
    }
}
