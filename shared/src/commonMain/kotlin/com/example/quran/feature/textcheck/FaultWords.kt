package com.example.quran.feature.textcheck

import com.example.quran.core.data.ArabicCheck
import com.example.quran.core.data.TextCheck
import com.example.quran.core.data.TextFault
import com.example.quran.core.language.words.SettingsTextcheckText
import com.example.quran.core.language.words.SharedPlacesText

/** A fault of the downloaded text as the reader is told it: plain words, and no file name or line number, which mean nothing on the page ([faultReport] carries them to us). */
internal fun faultSentence(fault: TextFault): String = when (fault) {
    is TextFault.NotUtf8 -> SettingsTextcheckText.notUtf8
    is TextFault.Changed -> SettingsTextcheckText.changed
    is TextFault.BadLine -> SettingsTextcheckText.badLine
    is TextFault.OutOfOrder ->
        if (fault.surah == 0) SettingsTextcheckText.badStart
        else SettingsTextcheckText.outOfOrder(fault.surah, fault.ayah)
    is TextFault.EmptyAyah -> SettingsTextcheckText.emptyAyah(fault.ayah, fault.surah)
    is TextFault.WrongCount -> SettingsTextcheckText.wrongCount(fault.surah, ayat(fault.found), fault.expected)
    is TextFault.NoticeMissing -> SettingsTextcheckText.noticeMissing
}

private fun ayat(count: Int): String = when (count) {
    0 -> SettingsTextcheckText.noAyat
    1 -> SharedPlacesText.ayatCount(1)
    else -> SharedPlacesText.ayatCount(count)
}

/** What goes into the letter to us from a check that failed: each file and what is wrong with it, exactly. It names places in files of the text, never a word of them, and nothing about the reader. */
internal fun faultReport(checked: TextCheck): String {
    val arabic = (checked.arabic as? ArabicCheck.Broken)?.found?.let { "${it.file}: ${it.fault.detail}" }
    val shipped = checked.files.filterNot { it.matches }.map { SettingsTextcheckText.differs(it.path) }
    return (listOfNotNull(arabic) + shipped).joinToString("\n")
}
