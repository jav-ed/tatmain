package com.example.quran.core.design.marks.quran.book

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser

/** Resolve the generated drawing by material once. A changed source must fail before it draws a wrong layer. */
internal object BookArt {
    val cover = PathParser().parsePathString(BOOK_COVER_CLOTH).toPath()
    val coverGilt = PathParser().parsePathString(BOOK_COVER_GILT).toPath()
    val coverInlay = PathParser().parsePathString(BOOK_COVER_INLAY).toPath()
    val insideGilt = BOOK_INSIDE.material(BookRole.Gilt, 1)
    val insideInlay = BOOK_INSIDE.material(BookRole.Inlay, 1)
    val paper = BOOK_PAGE.material(BookRole.Paper, 1)
    val border = BOOK_PAGE.material(BookRole.Gilt, 2)
    val frame = BOOK_PAGE.material(BookRole.Gilt, 2, 1)
    val corners = BOOK_PAGE.material(BookRole.Inlay, 1)

    // Abstract rules from the original illustration. They carry no letters.
    val lines = BOOK_LINES.map { it.words.toPath() }
}

private fun BookLayer.toPath(): Path = PathParser().parsePathString(path).toPath()

private fun List<BookLayer>.material(role: BookRole, count: Int, index: Int = 0): Path {
    val layers = filter { it.role == role }
    check(layers.size == count) { "Expected $count $role layers in book artwork, found ${layers.size}" }
    return layers[index].toPath()
}
