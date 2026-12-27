package com.example.quran.core.audio.spoken

import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.language.languageName
import com.example.quran.core.language.words.PlayerQueueText
import com.example.quran.core.model.AyahRef

/**
 * A translation of the Quran read aloud (feature A14). It is a kind of its own beside the reciters and never one of them: a reciter recites the words of Ar-Rahman, this voice reads what a translator wrote.
 * [reader] is who reads, null where the publisher does not name the person: then nobody is made up and the voice goes by its translation ([title]). [language] and [ownName] how the language is called in English and by its own speakers, [sign] the two letters that stand where a reciter has his face. [translation] is the text that is
 * read and [translationId] its id among the translations of the app, so the listener always knows what is heard. The sizes of the files and the ayah times are in a list per voice ([SpokenList]).
 */
data class TranslationVoice(
    val id: String,
    val reader: String?,
    val language: String,
    val ownName: String,
    val sign: String,
    val translation: String,
    val translationId: String,
    val shape: SpokenShape,
    val provider: DataProvider,
    /** The version of the translation at QuranEnc.com when its reading was taken up, which they ask to be named. Null for a source without versions. */
    val version: String? = null,
) {
    init { require((version != null) == (provider == DataProvider.QuranEnc)) { "$id: a reading of QuranEnc.com names the version of its translation, and only those have one" } }

    /** [language] as the reader calls it. */
    val languageName: String get() = languageName(language)

    /** The name the voice goes by: its reader, or the translation where the reader is not named. */
    val title: String get() = reader ?: translation

    /** Whether this is the language with the [code] of a phone. Android calls Filipino "fil", the translations call it "tl". */
    fun speaks(code: String): Boolean = translationId.substringBefore('.') == if (code == "fil") "tl" else code

    /** The line under [title]: the language, and what the title does not say already. */
    val detail: String get() = "$ownName · ${if (reader != null) translation else PlayerQueueText.readFor(provider.displayName)}"
}

/** How a reading is cut into files, with the address of a file. */
sealed interface SpokenShape {
    /** A file per ayah; {n} is the number of the ayah in the whole Quran, or {surah} and {ayah} are its place in three digits each. */
    data class PerAyah(val address: String) : SpokenShape {
        init { require("{n}" in address || ("{surah}" in address && "{ayah}" in address)) { "The address of a reading per ayah has neither {n} nor {surah} and {ayah}: $address" } }

        fun of(ref: AyahRef, number: Int): String =
            address.replace("{n}", "$number").replace("{surah}", "${ref.surah}".padStart(3, '0')).replace("{ayah}", "${ref.ayah}".padStart(3, '0'))
    }

    /** A file per surah, {surah} is its number in three digits. Each ayah is a part of it, cut by the times we made ourselves (Project_Manag/Docs/Spoken_Translations/german_Ayah_Times.md). */
    data class PerSurah(val address: String) : SpokenShape {
        init { require("{surah}" in address) { "The address of a reading per surah has no {surah}: $address" } }
    }
}
