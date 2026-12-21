package com.example.quran.core.design.components.pages

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.quran.core.design.components.controls.buttons.BackButton
import com.example.quran.core.design.components.controls.HairlineDivider
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.layout.Spacing
import com.example.quran.core.design.theme.QuranTheme

/**
 * The frame of every plain page (menu, settings, credits): a back button and a title on top, and a scrolling
 * column below. The content never grows wider than the reading column, so lines stay comfortable on a
 * tablet or a desktop window. One frame for all pages keeps them looking and behaving the same.
 * The content stands [Spacing.pageSide] from the sides, the margin of the All surahs page and the main menu: the glyph of the back arrow is 26 dp in, so with 24 dp the arrow,
 * the labels and the lines share one left edge (it was 16 dp until 2026-10-22, when the arrow stood 10 dp right of everything under it).
 */
@Composable
fun PageScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** One or two icon buttons at the end of the top line, for the one thing a page lets the reader do besides reading it (the choices of the prayer times). */
    actions: @Composable RowScope.() -> Unit = {},
    /** What stays under the header while the rest of the page scrolls: a live preview that the choices below it change, so it is in sight whenever one is made. */
    pinned: @Composable () -> Unit = {},
    /** A new panel starts at the top without disposing the pinned controls that still own keyboard focus. */
    panelKey: Any? = Unit,
    /** Optional state for an inner level that returns to the same scroll position. The header stays anchored. */
    panelScroll: ScrollState? = null,
    panelModifier: Modifier = Modifier,
    /** Static page art stays behind the controls and out of the scroll and accessibility order. */
    decoration: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = QuranTheme.colors
    Box(
        modifier = modifier.fillMaxSize().background(colors.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        decoration()
        Column(modifier = Modifier.widthIn(max = Spacing.readingColumn).fillMaxSize()) {
            PageHeader(title, onBack, actions)
            pinned()
            key(panelKey) {
                Column(
                    modifier = panelModifier.fillMaxSize().verticalScroll(panelScroll ?: rememberScrollState()).padding(horizontal = Spacing.pageSide, vertical = Spacing.l),
                    verticalArrangement = Arrangement.spacedBy(Spacing.l),
                    content = content,
                )
            }
        }
    }
}

/** The top of every page: the back button, the title and a hairline under them. A page that scrolls a list of its own (the All surahs page) puts it on top itself. */
@Composable
fun PageHeader(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) =
    PageHeader(onBack, actions) { room -> QuranText(title, QuranTheme.typography.title, modifier = room) }

/**
 * The same top with the title as a slot, for a page whose bar says something that changes while the page scrolls (the dua page: the section's name, then the dua's own once its title has
 * scrolled away). [title] is given the room the title has between the back button and the [actions], and draws in it.
 */
@Composable
fun PageHeader(onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}, title: @Composable (room: Modifier) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.s, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BackButton(onClick = onBack)
        title(Modifier.weight(1f).padding(horizontal = Spacing.s))
        actions()
    }
    HairlineDivider()
}
