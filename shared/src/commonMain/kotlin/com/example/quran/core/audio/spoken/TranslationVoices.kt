package com.example.quran.core.audio.spoken

import com.example.quran.core.download.model.DataProvider

/** The readings the app offers, one per language to begin with. Which others exist and why these were taken: Quran_Resources, Project_Manag/Docs/External/Spoken_Translations. */
object TranslationVoices {
    /** Chosen by the owner over Ibrahim Walk, 2026-12-23. It reads the English text a new reader sees first, word for word. */
    val English = TranslationVoice(
        "en.rwwad", null, "English", "English", "En", "Rowwad Translation Center", "en.rwwad",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/english_rwwad/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.0.22",
    )

    // The owner has heard and liked each of these (2026-12-23).
    val Azerbaijani = TranslationVoice(
        "az.musayev", null, "Azerbaijani", "Azərbaycanca", "Az", "Ali Khan Musayev", "az.musayev_quranenc",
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

    // Taken up before the owner heard them (2026-12-23); checked by an audio colleague. A reader is named only where the files name one who is not the translator.
    val Assamese = TranslationVoice(
        "as.rafeeq", null, "Assamese", "অসমীয়া", "As", "Rafiqul Islam Habibur-Rahman", "as.rafeeq",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/assamese_rafeeq/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.0.5",
    )
    val Chinese = TranslationVoice(
        "zh.suliman", "马靖", "Chinese", "中文", "Zh", "Muhammad Makeen", "zh.suliman",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/chinese_suliman/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.0.8",
    )
    val Persian = TranslationVoice(
        "fa.ih", null, "Persian", "فارسی", "Fa", "Rowwad Translation Center", "fa.ih",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/persian_ih/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.1.3",
    )
    val Sinhala = TranslationVoice(
        "si.mahir", null, "Sinhala", "සිංහල", "Si", "Rowwad Translation Center", "si.mahir",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/sinhalese_mahir/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.0.6",
    )
    val Somali = TranslationVoice(
        "so.yacob", null, "Somali", "Soomaali", "So", "Abdullah Hasan Yaqoub", "so.yacob",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/somali_yacob/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.0.28",
    )

    /** The abridged edition of the translation: only this one is read aloud. */
    val Tamil = TranslationVoice(
        "ta.omar", null, "Tamil", "தமிழ்", "Ta", "Omar Sharif, abridged", "ta.omar",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/tamil_omar_brief/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.0.2",
    )

    val Vietnamese = TranslationVoice(
        "vi.rwwad", "Mách Zên", "Vietnamese", "Tiếng Việt", "Vi", "Rowwad Translation Center", "vi.rwwad",
        SpokenShape.PerAyah("https://d.quranenc.com/data/audio/vietnamese_rwwad/{surah}{ayah}.mp3"), DataProvider.QuranEnc, version = "1.0.10",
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

    /** In the order they are listed: by the English name of the language, as the list of the written translations is. */
    val all = listOf(Assamese, Azerbaijani, Chinese, Dutch, English, Filipino, French, German, Persian, Portuguese, Sinhala, Somali, Tamil, Urdu, Vietnamese)

    /** The voice with this id. An id that is not here is broken data, so this stops instead of choosing another. */
    fun byId(id: String): TranslationVoice = all.firstOrNull { it.id == id } ?: error("There is no translation voice with the id $id")

    /** The voice a reader is offered first: one in the language of the translation they read ([translationId], such as de.aburida), else English. */
    fun forReaderOf(translationId: String?): TranslationVoice =
        all.firstOrNull { it.translationId.substringBefore('.') == translationId?.substringBefore('.') } ?: English

    /**
     * The few a listener has at hand, so nobody searches the whole list for the language they use: the one [chosen], the phone's language ([device], such as "de") and those [used] last, at most [AT_HAND].
     * They keep the order of [all], so a choice among them moves nothing under the finger.
     */
    fun atHand(chosen: TranslationVoice, device: String, used: List<String>): List<TranslationVoice> {
        val near = (listOf(chosen) + listOfNotNull(all.firstOrNull { it.speaks(device) }) + used.map(::byId)).distinct().take(AT_HAND)
        return all.filter { it in near }
    }

    const val AT_HAND = 4
}
