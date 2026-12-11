package com.example.quran.core.data

/**
 * What a Tanzil text file fails on, as facts: [detail] says it exactly, for the log and for the letter to us, and the check page says the same in plain words.
 * No fault ever holds a word of the file, only where in it the fault is.
 */
sealed class TextFault(val detail: String) {
    class NotUtf8 : TextFault("it is not valid UTF-8")

    /** The text changed on the phone after it arrived, and was removed. */
    class Changed : TextFault("it is not the file that arrived on this phone, so it was removed")

    /** A line that is neither an ayah nor part of the notice, or line endings that are not plain. */
    class BadLine(detail: String) : TextFault(detail)

    /** The ayat stop following each other after [surah]:[ayah]; surah 0 means the very first line is already wrong. */
    class OutOfOrder(val surah: Int, val ayah: Int, detail: String) : TextFault(detail)

    class EmptyAyah(val surah: Int, val ayah: Int, detail: String) : TextFault(detail)

    class WrongCount(val surah: Int, val found: Int, val expected: Int) : TextFault("surah $surah has $found ayat, the tables of the app say $expected")

    class NoticeMissing : TextFault("the notice of Tanzil at its end is missing")
}

/** A file that does not have the shape of a Tanzil text. */
class TanzilShapeException(val fault: TextFault) : IllegalArgumentException(fault.detail)

/** The fault of one file of the text, by the file's name. */
data class FileFault(val file: String, val fault: TextFault)
