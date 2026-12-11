package com.example.quran.core.design.marks.quran

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.quran.core.design.marks.quran.book.BOOK_COVER_GILT
import com.example.quran.core.design.marks.quran.book.BOOK_COVER_INLAY
import com.example.quran.core.design.marks.quran.book.BOOK_COVER_X
import com.example.quran.core.design.marks.quran.book.BOOK_COVER_Y
import com.example.quran.core.design.theme.QuranTheme

/** The height the Quran mark is drawn at (owner, 2026-11-02). At this size the gold of the cover is still a frame, a medallion and a chain border; much smaller it is only a texture. */
val QURAN_MARK_HEIGHT: Dp = 32.dp

// The cover is 54 by 80 units. Its ornament is the one of the book (QuranBookPaths.kt), which stands at BOOK_COVER_X, BOOK_COVER_Y in the units of the whole book, so it is moved back to the corner here. The edge line of the cloth is 0.9 wide, so half of it stands outside the cover and the picture keeps that room.
private const val COVER_WIDTH = 54f
private const val COVER_HEIGHT = 80f
private const val EDGE_ROOM = 0.6f
private const val VIEW_WIDTH = COVER_WIDTH + 2 * EDGE_ROOM
private const val VIEW_HEIGHT = COVER_HEIGHT + 2 * EDGE_ROOM

// The materials of the web book (ink_Piece.css of Rishta Web), in the colours of this app: the cloth is the deep green of the deep card (`heroDeep`), the gold of the fine lines and small shapes is the
// gold of that card (`heroOrnament`), and the edge line is the cloth turned dark. The web book mixes its cloth from its own brand green the same way. The mark is a picture of a book and is never tinted.
private const val EDGE_DARKNESS = 0.55f
private const val CLOTH_SHAPE = "M3.2 0H50.8a3.2 3.2 0 0 1 3.2 3.2V76.8a3.2 3.2 0 0 1-3.2 3.2H3.2A3.2 3.2 0 0 1 0 76.8V3.2A3.2 3.2 0 0 1 3.2 0z"
private const val CLOTH_EDGE_WIDTH = 0.9f
private const val GILT_WIDTH = 0.5f

// The two texts are about 31 KB of path data, which Compose's own PathParser turns into paths once, on first use; the vector is built from them for the colours of the theme.
private val clothPath by lazy { PathParser().parsePathString(CLOTH_SHAPE).toNodes() }
private val giltPath by lazy { PathParser().parsePathString(BOOK_COVER_GILT).toNodes() }
private val inlayPath by lazy { PathParser().parsePathString(BOOK_COVER_INLAY).toNodes() }

private fun buildCover(cloth: Color, gold: Color): ImageVector = ImageVector.Builder(
    name = "quran-cover",
    defaultWidth = QURAN_MARK_HEIGHT * (VIEW_WIDTH / VIEW_HEIGHT),
    defaultHeight = QURAN_MARK_HEIGHT,
    viewportWidth = VIEW_WIDTH,
    viewportHeight = VIEW_HEIGHT,
).apply {
    group(translationX = EDGE_ROOM, translationY = EDGE_ROOM) {
        addPath(
            pathData = clothPath,
            fill = SolidColor(cloth),
            stroke = SolidColor(lerp(cloth, Color.Black, EDGE_DARKNESS)),
            strokeLineWidth = CLOTH_EDGE_WIDTH,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    group(translationX = EDGE_ROOM - BOOK_COVER_X, translationY = EDGE_ROOM - BOOK_COVER_Y) {
        addPath(pathData = giltPath, stroke = SolidColor(gold), strokeLineWidth = GILT_WIDTH, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        addPath(pathData = inlayPath, fill = SolidColor(gold))
    }
}.build()

@Composable
private fun rememberCover(): ImageVector {
    val colors = QuranTheme.colors
    return remember(colors.heroDeep, colors.heroOrnament) { buildCover(colors.heroDeep, colors.heroOrnament) }
}

/**
 * The Quran mark (Project_Manag/Docs/Design/quran_Mark.md): the cover of the Quran of the Rishta Web book, green cloth with its gold frame, chain border and medallion, drawn from the paths of
 * that book's own generator (Code/Development/Icons/quran_book_to_kotlin.py). It is a picture whose colours come from the theme (the deep card's green and gold), so it is not tinted with the colour of a place, and it is never mirrored: a
 * right-to-left layout leaves it as it is. It stands beside the name of the Quran section, never alone and never on a control that removes something, so it says nothing to a screen reader.
 */
@Composable
fun QuranMark(modifier: Modifier = Modifier) {
    Image(imageVector = rememberCover(), contentDescription = null, modifier = modifier.height(QURAN_MARK_HEIGHT).aspectRatio(VIEW_WIDTH / VIEW_HEIGHT))
}

/** The mark filling the room it is given, keeping its shape: the placeholder of a line of words (see [ReadingNameText]) has the size, not the mark. */
@Composable
internal fun QuranMarkFilling(modifier: Modifier = Modifier) {
    Image(imageVector = rememberCover(), contentDescription = null, modifier = modifier.fillMaxSize())
}
