package com.example.quran.navigation

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.QuranMetadata
import com.example.quran.core.model.SURAH_COUNT

/** A place a link from outside the app names: a surah, its first ayah, and its last ayah (the same as the first for a single ayah). */
data class LinkedPlace(val surah: Int, val ayah: Int, val lastAyah: Int)

// quran://read/2:34 for an ayah, quran://read/2:34-40 for a range inside one surah.

/** The link that opens the reader at [ref], in the form [parseReaderLink] reads: the home screen widget opens the reader with it. */
fun readerLink(ref: AyahRef): String = "quran://read/${ref.surah}:${ref.ayah}"
private val READER_LINK = Regex("^quran://read/(\\d{1,3}):(\\d{1,3})(?:-(\\d{1,3}))?$")

/**
 * The place a link names (feature N9), or null when the text is not a reader link of this app or names a place the Quran does
 * not have. A link comes from another app, so what it says is checked and a wrong one is ignored: it must not stop the app.
 * The same form is used by shared links, by the duas and by a notification, and the Android manifest opens the app for it.
 */
fun parseReaderLink(text: String, metadata: QuranMetadata): LinkedPlace? {
    val match = READER_LINK.matchEntire(text.trim()) ?: return null
    val surah = match.groupValues[1].toInt()
    val ayah = match.groupValues[2].toInt()
    val last = match.groupValues[3].ifEmpty { match.groupValues[2] }.toInt()
    if (surah !in 1..SURAH_COUNT || ayah < 1 || last < ayah) return null
    // The last ayah is the one that can run past the end of the surah, and the first is never after it.
    return LinkedPlace(surah, ayah, last).takeIf { metadata.contains(AyahRef(surah, last)) }
}
