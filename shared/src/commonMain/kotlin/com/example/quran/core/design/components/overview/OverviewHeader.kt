package com.example.quran.core.design.components.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.components.controls.FullScreenButton
import com.example.quran.core.design.components.text.QuranText
import com.example.quran.core.design.theme.QuranTheme

/**
 * What the full-screen button of the open view opens, as [OverviewFrame] puts it in place for [OverviewHeader]; null for a view that has no page of its own. A lambda of a screen is made again
 * on every recomposition, so the value is read by the head alone and a new one recomposes only that.
 */
internal val LocalOverviewFullScreen = compositionLocalOf<(() -> Unit)?> { null }

/** How near a finger that pulls the open view on is to opening its page, 0 to 1 ([OverviewSlides.fullPull]); the button of the head answers by it. Read where it is drawn, so a pull recomposes nothing. */
internal val LocalOverviewPull = compositionLocalOf<() -> Float> { { 0f } }

// The icon of the button is 20 dp in a target of 48. The row gives it only this room, a little more than the icon, and the target reaches over it on both sides: a long title keeps its room (the
// month of the calendar stays on one line on a narrow phone), the icon stands at the edge of the content, and the target still has the width of a finger.
private val BUTTON_ROOM = 24.dp

/**
 * The head of a view: its name in the serif of the app's titles and under it, quietly, what it is about now (the place of the prayer times, the month), and at the end of the row the
 * [FullScreenButton] when the view has a full page. Every view shows its head with this and the frame says what the button opens ([OverviewFrame]), so the way to the full page stands in
 * the same place in every view and a new view cannot forget it.
 */
@Composable
fun OverviewHeader(title: String, line: String?) {
    val typography = QuranTheme.typography
    val fullScreen = LocalOverviewFullScreen.current
    val pull = LocalOverviewPull.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            QuranText(title, typography.title, modifier = Modifier.semantics { heading() })
            if (line != null) QuranText(line, typography.caption, color = QuranTheme.colors.textSecondary)
        }
        if (fullScreen != null) Box(Modifier.size(BUTTON_ROOM)) { FullScreenButton(fullScreen, Modifier.wrapContentSize(Alignment.Center, unbounded = true), pull = pull) }
    }
}
