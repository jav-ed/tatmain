package com.example.quran.feature.textcheck

import com.example.quran.core.data.ArabicCheck
import com.example.quran.core.data.TextCheck
import com.example.quran.core.data.TextFault

/** A fault of the downloaded text as the reader is told it: plain words, and no file name or line number, which mean nothing on the page ([faultReport] carries them to us). */
internal fun faultSentence(fault: TextFault): String = when (fault) {
    is TextFault.NotUtf8 -> "The text cannot be read: some of its characters are broken."
    is TextFault.Changed -> "The text changed on this phone after it arrived, so it was removed."
    is TextFault.BadLine -> "A line of the text is not in the expected form."
    is TextFault.OutOfOrder ->
        if (fault.surah == 0) "The text does not begin with the first ayah."
        else "The ayat of surah ${fault.surah} are not in order after ayah ${fault.ayah}."
    is TextFault.EmptyAyah -> "Ayah ${fault.ayah} of surah ${fault.surah} is empty."
    is TextFault.WrongCount -> "Surah ${fault.surah} has ${ayat(fault.found)}; there should be ${fault.expected}."
    is TextFault.NoticeMissing -> "Tanzil's notice at the end of the text is missing."
}

private fun ayat(count: Int): String = when (count) {
    0 -> "no ayat"
    1 -> "1 ayah"
    else -> "$count ayat"
}

/** What goes into the letter to us from a check that failed: each file and what is wrong with it, exactly. It names places in files of the text, never a word of them, and nothing about the reader. */
internal fun faultReport(checked: TextCheck): String {
    val arabic = (checked.arabic as? ArabicCheck.Broken)?.found?.let { "${it.file}: ${it.fault.detail}" }
    val shipped = checked.files.filterNot { it.matches }.map { "${it.path}: differs from what the build recorded" }
    return (listOfNotNull(arabic) + shipped).joinToString("\n")
}
