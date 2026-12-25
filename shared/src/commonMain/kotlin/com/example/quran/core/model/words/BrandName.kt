package com.example.quran.core.model.words

import com.example.quran.core.model.AyahRef
import com.example.quran.core.model.text.Passages

/**
 * The name of the app and where it comes from (Project_Manag/Docs/Brand/app_Name.md): Tatmain is the verb the Quran uses in ayah 28 of
 * Ar-Ra'd for the hearts finding peace. The Arabic word of the name is never typed in this code. It is cut out of the imported text of
 * that ayah, so what is shown is the file's own word with its vowels and its ending, and [arabic] stops the app if the word at that
 * place is not the one the name is about.
 */
object BrandName {
    const val LATIN = "Tatmain"

    val AYAH = AyahRef(13, 28)

    // The ayah has the word twice: with the letter wa in front at the third place and alone at the eleventh. The alone one is the name.
    private const val WORD_INDEX = 10

    // The three letters of the root, ta-ha, mim and nun, as code points, so no Quran text is typed to find the word.
    private val ROOT = listOf('ط', 'م', 'ن')

    fun arabic(text: Passages): String {
        val words = text.ayah(AYAH).split(' ')
        val word = words.getOrNull(WORD_INDEX) ?: error("The ayah $AYAH has ${words.size} words, the name is its ${WORD_INDEX + 1}th")
        check(ROOT.all { it in word }) { "The word at place ${WORD_INDEX + 1} of $AYAH is not the one the name is about" }
        return word
    }
}
