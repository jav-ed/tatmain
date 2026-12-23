package quran.build

/**
 * Which asset files go into the app, and where they land inside the generated Compose resources.
 * Source paths are relative to the assets folder (see Project_Manag/Docs/Assets/local_Copy.md), targets
 * follow the Compose resources layout: `files/` for data, `font/` for fonts (lower-case letters, digits
 * and underscores only in the file name).
 *
 * The choice of translations is a development default so the reader can show a translation. Which
 * translations ship is the owner's decision: Project_Manag/Docs/Assets/Categories/translations.md
 */
object QuranAssetImports {
    val all: Map<String, String> = mapOf(
        "Text/Tanzil/quran-uthmani.txt" to "files/quran/quran-uthmani.txt",
        "Text/Tanzil/quran-simple-clean.txt" to "files/quran/quran-simple-clean.txt",
        "Text/Tanzil/quran-data.xml" to "files/quran/quran-data.xml",
        // Names and headings in the Indo-Pak layout still use this font. Standalone Arabic for reading comes from Tanzil.
        "Fonts/KFGQPC/HafsNastaleeq_Ver10.otf" to "font/kfgqpc_hafs_nastaleeq.otf",
        // The Indo-Pak text of QuranWBW.com and the font made for it: allowed only together, unchanged and for the Quran only (Quran_Assets: Permissions/Granted/quran_Wbw.md).
        "Text/QuranWBW/IP-M-ABA-WA.txt" to "files/quran/indopak-quranwbw.txt",
        "Fonts/QuranWBW/AlQuranNeo5x3-Arabic.ttf" to "font/alquran_neo_indopak.ttf",
        // The English a new reader sees first (owner, 2026-12-23), with the translators' explanations and its version inside. Why this one: Quran_Resources, External/Written_Translations/english.md.
        "Translations/QuranEnc/english_rwwad.csv" to "files/quran/translations/en.rwwad.csv",
        "Translations/Tanzil/en.sahih.txt" to "files/quran/translations/en.sahih.txt",
        "Translations/Tanzil/de.aburida.txt" to "files/quran/translations/de.aburida.txt",
        "Translations/Tanzil/ur.jalandhry.txt" to "files/quran/translations/ur.jalandhry.txt",
        "Translations/Tanzil/en.transliteration.txt" to "files/quran/translations/en.transliteration.txt",
        "Fonts/Amiri/AmiriQuran.ttf" to "font/amiri_quran.ttf",
        "Fonts/KFGQPC/UthmanicHafs1 Ver09.otf" to "font/kfgqpc_uthmanic_hafs.otf",
        "Fonts/Urdu/NotoNastaliqUrdu/NotoNastaliqUrdu.ttf" to "font/noto_nastaliq_urdu.ttf",
        // Offline interface/title faces. Additional Latin faces are verified downloads, including their original OFL notices (font_Downloads.md).
        "Fonts/Latin/Figtree/Figtree.ttf" to "font/figtree.ttf",
        "Fonts/Latin/Newsreader/Newsreader.ttf" to "font/newsreader.ttf",
        // The primary portraits and their attribution (Reciters/Pictures/primary.py): small, so the reciter list works offline.
        // the first time it opens, offline. ImportQuranAssets checks that every line of the list has its picture here and the other way round.
        "Images/Reciters/Portraits/credits.txt" to "files/reciters/credits.txt",
        "Images/Reciters/Gallery/catalog.txt" to "files/reciters/gallery.txt",
        "Images/Reciters/Portraits/ar.saoodshuraym.webp" to "files/reciters/ar.saoodshuraym.webp",
        "Images/Reciters/Portraits/ar.mahermuaiqly.webp" to "files/reciters/ar.mahermuaiqly.webp",
        "Images/Reciters/Portraits/ar.husary.webp" to "files/reciters/ar.husary.webp",
        "Images/Reciters/Portraits/ar.ahmedajamy.webp" to "files/reciters/ar.ahmedajamy.webp",
        "Images/Reciters/Portraits/ar.hudhaify.webp" to "files/reciters/ar.hudhaify.webp",
        "Images/Reciters/Portraits/ar.abdurrahmaansudais.webp" to "files/reciters/ar.abdurrahmaansudais.webp",
        "Images/Reciters/Portraits/mp3quran.55.webp" to "files/reciters/mp3quran.55.webp",
    )
}
