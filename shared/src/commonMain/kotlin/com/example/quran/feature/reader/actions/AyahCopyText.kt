package com.example.quran.feature.reader.actions

import com.example.quran.core.language.words.ReaderShareText
import com.example.quran.core.model.SurahInfo

/**
 * The text that goes to the clipboard when an ayah is copied (feature R15) and to the share sheet when it is shared (P8): the Arabic as imported, the
 * translation as imported when one is shown, then the place and where the text comes from. The Arabic and the
 * translation are put in as they are, nothing is trimmed or changed. Only the lines after them are our own words,
 * and they carry the credit that Tanzil and QuranEnc ask for (Quran_Resources: Project_Manag/Docs/External/Providers/Text_And_Fonts/tanzil_Project.md).
 *
 * [arabicSource] is who published the Arabic (ArabicScript.source). [translationCredit] names the translation and its source (TranslationInfo.credit). [translation] and it belong together: both are given or both are null.
 */
fun ayahCopyText(surah: SurahInfo, ayah: Int, arabic: String, arabicSource: String, translation: String?, translationCredit: String?): String =
    passageCopyText(surah, ayah, listOf(arabic), arabicSource, translation?.let { listOf(it) }, translationCredit)

/**
 * The same for a run of ayat (feature P1): [arabic] holds the ayat of one surah from ayah [first] on, and [translation], when given, the
 * translations of the same ayat. Each ayah is its Arabic and then its translation, a blank line apart from the next ayah. The place
 * names the run ("Al-Baqara 2:5-9"). One ayah gives exactly the text of [ayahCopyText].
 * [notices] are the mistakes we know of in this translation at these ayat, in our own words (`noticesFor`): whoever gets the text sees them too.
 */
fun passageCopyText(surah: SurahInfo, first: Int, arabic: List<String>, arabicSource: String, translation: List<String>?, translationCredit: String?, notices: List<String> = emptyList()): String {
    require(arabic.isNotEmpty()) { "A copied passage needs at least one ayah" }
    require((translation == null) == (translationCredit == null)) { "A copied translation needs its name, and a name needs its translation" }
    require(translation == null || translation.size == arabic.size) { "The translation has ${translation?.size} ayat, the Arabic ${arabic.size}" }
    val last = first + arabic.size - 1
    return buildString {
        arabic.forEachIndexed { index, text ->
            if (index > 0) append("\n\n")
            append(text)
            if (translation != null) append("\n").append(translation[index])
        }
        append("\n\n").append(surah.transliteratedName).append(' ').append(surah.number).append(':').append(first)
        if (last > first) append('-').append(last)
        append("\n").append(ReaderShareText.arabicText(arabicSource))
        if (translationCredit != null) append("\n").append(ReaderShareText.translation(translationCredit))
        notices.forEach { append('\n').append(it) }
    }
}
