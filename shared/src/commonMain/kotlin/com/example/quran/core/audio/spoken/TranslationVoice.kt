package com.example.quran.core.audio.spoken

import com.example.quran.core.download.model.DataProvider

/**
 * A translation of the Quran read aloud (feature A14). It is a kind of its own beside the reciters and never one of them: a reciter recites the words of Ar-Rahman, this voice reads what a translator wrote.
 * [reader] is who reads, [language] and [ownName] how the language is called in English and by its own speakers, [sign] the two letters that stand where a reciter has his face. [translation] is the text that is
 * read and [translationId] its id among the translations of the app, so the listener always knows what is heard. The sizes of the files and the ayah times are in a list per voice ([SpokenList]).
 */
data class TranslationVoice(
    val id: String,
    val reader: String,
    val language: String,
    val ownName: String,
    val sign: String,
    val translation: String,
    val translationId: String,
    val shape: SpokenShape,
    val provider: DataProvider,
)

/** How a reading is cut into files, with the address of a file. */
sealed interface SpokenShape {
    /** A file per ayah; {n} is the number of the ayah in the whole Quran. */
    data class PerAyah(val address: String) : SpokenShape {
        init { require("{n}" in address) { "The address of a reading per ayah has no {n}: $address" } }
    }

    /** A file per surah, {surah} is its number in three digits. Each ayah is a part of it, cut by the times we made ourselves (Project_Manag/Docs/Spoken_Translations/german_Ayah_Times.md). */
    data class PerSurah(val address: String) : SpokenShape {
        init { require("{surah}" in address) { "The address of a reading per surah has no {surah}: $address" } }
    }
}

/** The readings the app offers, one per language to begin with. Which others exist and why these were taken: Quran_Resources, Project_Manag/Docs/External/Spoken_Translations. */
object TranslationVoices {
    val English = TranslationVoice(
        "en.walk", "Ibrahim Walk", "English", "English", "En", "Saheeh International", "en.sahih",
        SpokenShape.PerAyah("https://cdn.islamic.network/quran/audio/192/en.walk/{n}.mp3"), DataProvider.IslamicNetwork,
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

    /** In the order of the page where a language is chosen: by its name in English. */
    val all = listOf(English, German, Urdu)

    /** The voice with this id. An id that is not here is broken data, so this stops instead of choosing another. */
    fun byId(id: String): TranslationVoice = all.firstOrNull { it.id == id } ?: error("There is no translation voice with the id $id")

    /** The voice a reader is offered first: one in the language of the translation they read ([translationId], such as de.aburida), else English. */
    fun forReaderOf(translationId: String?): TranslationVoice =
        all.firstOrNull { it.translationId.substringBefore('.') == translationId?.substringBefore('.') } ?: English
}
