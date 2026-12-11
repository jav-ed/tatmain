package com.example.quran.core.design.marks.quran.book

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.motion.LocalSystemReducesMotion
import com.example.quran.core.design.theme.QuranTheme

/** The width the book is drawn at on a page (about the 12 rem the web book takes on a phone): wide enough for the lines of the cover to be seen, narrow enough to leave the words their place. */
val QURAN_BOOK_WIDTH: Dp = 176.dp

/** The beat the Bismillah is read in before the book begins to move (the web book's `--ink-wait`, "so that the title is read first"): a page that has words above or beside the book passes it. */
const val QURAN_BOOK_WAIT_SECONDS = 1f

/**
 * The large picture of the Quran (Project_Manag/Docs/Design/quran_Mark.md): the book of the Rishta Web landing page, drawn from the paths of that book's own generator (Code/Development/Icons/
 * quran_book_to_kotlin.py) and moved as `ink_Book.css` moves it. A pen draws the closed book, the cover swings over the spine and lands, the lines are written one after another, a ribbon drops,
 * and the book rests open at its first page. The lines stand for words, never for letters. With less motion asked for ([LocalSystemReducesMotion]) it is the open book at rest from the start.
 *
 * It is a picture, not a control: it says nothing to a screen reader, and the words beside it do. Its width is the caller's; the height follows. [ground] is what it stands on (the paper of the page). The move begins [startDelaySeconds] after the book appears.
 */
@Composable
fun QuranBook(modifier: Modifier = Modifier, ground: Color = QuranTheme.colors.background, startDelaySeconds: Float = 0f) {
    val reduced = LocalSystemReducesMotion.current
    val clock = remember { Animatable(if (reduced) BOOK_TOTAL_SECONDS else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) clock.snapTo(BOOK_TOTAL_SECONDS) else clock.animateTo(BOOK_TOTAL_SECONDS, tween((BOOK_TOTAL_SECONDS * 1000).toInt(), (startDelaySeconds * 1000).toInt(), LinearEasing))
    }
    val ink = rememberBookInk(ground)
    // The clock is read while drawing, so a frame of the move draws again and nothing is composed again.
    Canvas(modifier.aspectRatio(BOOK_VIEW_WIDTH / BOOK_VIEW_HEIGHT)) { drawBook(BOOK_ART, ink, bookPoseAt(clock.value)) }
}
