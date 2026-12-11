package com.example.quran.core.design.marks.quran.book

/**
 * What a layer of the book is, as in `ink_Piece.css` of the Rishta Web site: the cloth of the cover with its dark edge ([Bound]), the gilded page edges ([Gold]), the fine gold lines ([Gilt]) and the small
 * gold shapes ([Inlay]) of the ornament, the page ([Paper]) and the tint under a line ([Stone]), the lines of the stand ([Line]) and the ruled ones ([Thread]), the words ([Writing]) and the ribbon ([Ribbon]).
 */
internal enum class BookRole { Line, Thread, Writing, Stone, Paper, Gilt, Inlay, Ribbon, Bound, Gold }

/** One path of the book, as SVG path text in the units of the web book (QuranBookPaths.kt, written by Code/Development/Icons/quran_book_to_kotlin.py). */
internal class BookLayer(val role: BookRole, val path: String)

/** A line of writing and the soft tint that runs under it while it is written. */
internal class BookLine(val words: BookLayer, val tint: BookLayer)
