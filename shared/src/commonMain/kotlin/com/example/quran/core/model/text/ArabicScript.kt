package com.example.quran.core.model.text

import com.example.quran.core.language.words.SettingsChoicesText

/**
 * The scripts the Arabic text of the Quran can be shown in (feature R18, [Decisions](Project_Manag/Docs/Decisions/arabic_Scripts.md)).
 * Each edition has its own verified source and is shown with a matching font.
 *
 * [source] is who published the text, for the line that stands with every ayah that leaves the app (copied, shared, on a picture).
 * [endsAyah] says that the text closes every ayah with its own end sign and number, so the reader draws none of its own beside it.
 */
enum class ArabicScript(private val displayNameWords: () -> String, val bismillahInFirstAyah: Boolean, val endsAyah: Boolean, val source: String) {
    /** Tanzil's Uthmani text, the Madani orthography of the Madinah Mushaf. It is the reference text: word counts, the brand name and the search start from it. Its first ayah of a surah carries the Bismillah. */
    Madani({ SettingsChoicesText.madani }, bismillahInFirstAyah = true, endsAyah = false, source = "Tanzil Project, tanzil.net"),

    /**
     * The Indo-Pak text of QuranWBW.com with the pause and end signs of the printed copies. Those signs are characters that only the font made for it draws, and the provider allows the two only together:
     * keep this edition with its font in the reader and image cards. Plain text and the standalone Bismillah use Tanzil.
     * The conditions: Quran_Resources: Project_Manag/Docs/External/Permissions/Granted/quran_Wbw.md
     */
    IndoPakSigns({ SettingsChoicesText.indoPak }, bismillahInFirstAyah = false, endsAyah = true, source = "QuranWBW.com");

    val displayName: String get() = displayNameWords()
}
