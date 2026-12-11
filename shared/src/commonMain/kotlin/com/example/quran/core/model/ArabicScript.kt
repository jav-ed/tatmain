package com.example.quran.core.model

/**
 * The scripts the Arabic text of the Quran can be shown in (feature R18, [Decisions](Project_Manag/Docs/Decisions/arabic_Scripts.md)). They are different texts, each from its own
 * verified source, not one text in different fonts: the Indo-Pak orthography differs from the Madani one, so each script travels with the font made for it.
 *
 * [source] is who published the text, for the line that stands with every ayah that leaves the app (copied, shared, on a picture).
 * [endsAyah] says that the text closes every ayah with its own end sign and number, so the reader draws none of its own beside it.
 */
enum class ArabicScript(val displayName: String, val bismillahInFirstAyah: Boolean, val endsAyah: Boolean, val source: String) {
    /** Tanzil's Uthmani text, the Madani orthography of the Madinah Mushaf. It is the reference text: word counts, the brand name and the search start from it. Its first ayah of a surah carries the Bismillah. */
    Madani("Madani", bismillahInFirstAyah = true, endsAyah = false, source = "Tanzil Project, tanzil.net"),

    /** The Indo-Pak orthography, here the King Fahd Complex's Nastaleeq text. It holds no Bismillah in front of the first ayah of a surah, so the surah card shows it. */
    IndoPak("Indo-Pak", bismillahInFirstAyah = false, endsAyah = false, source = "King Fahd Glorious Quran Printing Complex"),

    /**
     * The Indo-Pak text of QuranWBW.com with the pause and end signs of the printed copies. Those signs are characters that only the font made for it draws, and the provider allows the two only together:
     * so this text is never put anywhere its font does not go with it ([apart]), and its font never draws anything else (ArabicFont.apart).
     * The conditions: Quran_Assets: Project_Manag/Docs/Permissions/Granted/quran_Wbw.md
     */
    IndoPakSigns("Indo-Pak", bismillahInFirstAyah = false, endsAyah = true, source = "QuranWBW.com"),
    ;

    /**
     * The script for words that leave the ayah they are part of: a copied text, which another app shows in a font of its own, and the Bismillah on its own, which is no numbered ayah there.
     * It is the script itself where its text can be read in any Arabic font.
     */
    val apart: ArabicScript get() = if (this == IndoPakSigns) IndoPak else this
}
