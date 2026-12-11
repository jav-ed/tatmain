package com.example.quran.core.personal

/** How many places a collection holds, in words (feature P2): "Nothing in it yet", "1 place", "3 places". */
fun AyahCollection.placesText(): String = when (passages.size) {
    0 -> "Nothing in it yet"
    1 -> "1 place"
    else -> "${passages.size} places"
}
