package com.example.quran.core.download.transfer

import com.example.quran.core.language.words.DownloadsWordsText

/** The server did not give a file, and it is asked again by itself: this is the [attempt]th time of [of]. The reader is told, so a wait is never unexplained (owner, 2026-12-01). */
data class Retry(val attempt: Int, val of: Int) {
    init { require(attempt in 2..of) { "The first try is no retry, and none comes after the last: $attempt of $of" } }

    /** The few words of it, the same wherever it shows. */
    val words: String get() = DownloadsWordsText.tryingAgain(attempt, of)
}
