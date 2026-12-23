package com.example.quran.core.audio.spoken

import com.example.quran.core.download.model.DataProvider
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

    /** The name the voice goes by: its reader, or the translation where the reader is not named. */
    val title: String get() = reader ?: translation

    /** The line under [title]: the language, and what the title does not say already. */
    val detail: String get() = "$ownName · ${if (reader != null) translation else "read for ${provider.displayName}"}"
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

/** The readings the app offers, one per language to begin with. Which others exist and why these were taken: Quran_Resources, Project_Manag/Docs/External/Spoken_Translations. */
object TranslationVoices {
    /** Chosen by the owner over Ibrahim Walk, 2026-12-23. It reads the English text a new reader sees first, word for word. */
    val English = TranslationVoice(
        "en.rwwad", null, "English", "English", "En", "Rowwad Translation Center", "en.rwwad",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/english_rwwad/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.0.22",
    )

    // The owner has heard and liked each of these (2026-12-23).
    val Azerbaijani = TranslationVoice(
        "az.musayev", null, "Azerbaijani", "Azərbaycanca", "Az", "Ali Khan Musayev", "az.musayev",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/azeri_musayev/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.0.4",
    )
    val Dutch = TranslationVoice(
        "nl.center", null, "Dutch", "Nederlands", "Nl", "Rowwad Translation Center", "nl.center",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/dutch_center/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "2.0.10",
    )
    val Filipino = TranslationVoice(
        "tl.rwwad", null, "Filipino", "Filipino", "Tl", "Rowwad Translation Center", "tl.rwwad",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/tagalog_rwwad/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.1.4",
    )
    val French = TranslationVoice(
        "fr.rashid", "Ali Ezzairy", "French", "Français", "Fr", "Rachid Maach", "fr.rashid",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/french_rashid/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.0.6",
    )
    val Portuguese = TranslationVoice(
        "pt.nasr", null, "Portuguese", "Português", "Pt", "Helmi Nasr", "pt.nasr",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/portuguese_nasr/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.4.1",
    )

    /** Chosen by the owner, 2026-12-22. He reads Bubenheim, not the German text built into the app (Abu Rida). */
    val German = TranslationVoice(
        "de.radhan", "Shaykh Neil Bin Radhan", "German", "Deutsch", "De", "Bubenheim & Elyas", "de.bubenheim",
        SpokenShape.PerSurah("https://d1.islamhouse.com/data/de/ih_sounds/chain/quran-audio-auf-deutsch/de-{surah}-quran-audio-auf-deutsch.mp3"), DataProvider.IslamHouse,
    )
    val Urdu = TranslationVoice(
        "ur.khan", "Shamshad Ali Khan", "Urdu", "اردو", "Ur", "Jalandhry", "ur.jalandhry",
        SpokenShape.PerAyah("https://cdn.islamic.network/quran/audio/64/ur.khan/{n}.mp3"), DataProvider.IslamicNetwork,
    )

    /** In the order of the page where a language is chosen: by its own name, which is what stands there; other scripts follow the Latin ones. */
    val all = listOf(Azerbaijani, German, English, Filipino, French, Dutch, Portuguese, Urdu)

    /** The voice with this id. An id that is not here is broken data, so this stops instead of choosing another. */
    fun byId(id: String): TranslationVoice = all.firstOrNull { it.id == id } ?: error("There is no translation voice with the id $id")

    /** The voice a reader is offered first: one in the language of the translation they read ([translationId], such as de.aburida), else English. */
    fun forReaderOf(translationId: String?): TranslationVoice =
        all.firstOrNull { it.translationId.substringBefore('.') == translationId?.substringBefore('.') } ?: English
}
