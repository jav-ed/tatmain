package com.example.quran.core.design.marks.quran.book

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.vector.PathParser

/** A path of the book, parsed once. [length] is the length of all its contours together, for the roles drawn with a pen (it is 0 for a fill). */
internal class DrawnLayer(val role: BookRole, val path: Path, val length: Float)

internal class DrawnLine(val words: DrawnLayer, val tint: DrawnLayer)

/** The book as the drawing needs it: every layer of QuranBookPaths.kt parsed into a path. */
internal class BookArt(
    val stand: List<DrawnLayer>,
    val block: List<DrawnLayer>,
    val page: List<DrawnLayer>,
    val lines: List<DrawnLine>,
    val outside: List<DrawnLayer>,
    val inside: List<DrawnLayer>,
    val ribbon: List<DrawnLayer>,
)

/** About 86 KB of path text, parsed on first use (a few frames of work once, then it stays). Both the pen and the writing need the lengths, so they are measured here. */
internal val BOOK_ART: BookArt by lazy {
    BookArt(
        stand = BOOK_STAND.map(::parse),
        block = BOOK_BLOCK.map(::parse),
        page = BOOK_PAGE.map(::parse),
        lines = BOOK_LINES.map { DrawnLine(parse(it.words), parse(it.tint)) },
        outside = BOOK_OUTSIDE.map(::parse),
        inside = BOOK_INSIDE.map(::parse),
        ribbon = BOOK_RIBBON.map(::parse),
    )
}

// The roles that are drawn as a line, so that a pen or a writing hand has a length to go along. The others are filled shapes.
private val STROKED = setOf(BookRole.Line, BookRole.Thread, BookRole.Writing, BookRole.Gilt, BookRole.Bound, BookRole.Gold)

private fun parse(layer: BookLayer): DrawnLayer {
    if (layer.role !in STROKED) return DrawnLayer(layer.role, PathParser().parsePathString(layer.path).toPath(), 0f)
    // A dash begins anew in every contour, and the web counts the length of the whole path as 1 (pathLength), so the pen goes the same absolute way along every contour. The generator gives each
    // contour its own absolute `M`, so the text can be cut there and each piece measured on its own.
    val path = Path()
    var length = 0f
    for (piece in layer.path.split('M')) {
        if (piece.isEmpty()) continue
        val contour = PathParser().parsePathString("M$piece").toPath()
        length += PathMeasure().apply { setPath(contour, false) }.length
        path.addPath(contour)
    }
    check(length > 0f) { "A ${layer.role} layer of the book has no length: the generator's path text '${layer.path.take(40)}' is not a line" }
    return DrawnLayer(layer.role, path, length)
}
