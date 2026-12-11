package com.example.quran.feature.player.sheet

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onAncestors
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction

// A name that starts in the margin of the page (the first sleep timer tab, "Cancel the timer" and "Stop and close the player" stand there so that their letters line up with the page) cannot be brought into
// view by performScrollTo: it asks for a sideways scroll that the page cannot give and then asks again for ever (the scroll parent of the sheet also reports a horizontal axis), see Docs/Setup/testing.md.
// The page is scrolled by its own scroll action instead, to its end, and the name is clicked where it then stands. Only for a name that stands in the last screen of its page: a name higher up is scrolled out of view.
@OptIn(ExperimentalTestApi::class)
internal fun SkikoComposeUiTest.scrollToTheEndAndClick(text: String) {
    onNodeWithText(text).onAncestors().filter(hasScrollAction()).onFirst().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, PAGE_END_SCROLL) }
    onNodeWithText(text).performClick()
}

// More than a page of the sheet can ever scroll in the test window (the options page is about 90 dp longer than the window), so the scroll ends at the end of the page.
private const val PAGE_END_SCROLL = 2_000f
