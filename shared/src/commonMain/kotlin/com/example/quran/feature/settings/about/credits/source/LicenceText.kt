package com.example.quran.feature.settings.about.credits.source

/**
 * A licence text as one paragraph per paragraph. The files of the licences are broken into lines of about 80 characters, and the screen breaks
 * them again, so every line would end twice. A single line break becomes a space and a blank line stays a paragraph break. The words are
 * not touched: a licence is shown as published, only the white space between the words is the screen's.
 */
fun unwrapParagraphs(text: String): String =
    text.trim().split(Regex("\n[ \t]*\n")).joinToString("\n\n") { paragraph ->
        paragraph.lines().joinToString(" ") { it.trim() }
    }
