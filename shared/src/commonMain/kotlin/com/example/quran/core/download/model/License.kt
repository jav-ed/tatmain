package com.example.quran.core.download.model

import com.example.quran.core.language.words.DownloadsKindsText

/**
 * The terms of something that can be downloaded, shown before the download and on the credits page. [short] is one line in our words,
 * [long] is the provider's terms as they are published (checked on the date in the investigation page), hidden until the reader asks.
 * There is no "I agree" gate: the file is public, the terms ask for credit, verbatim use and a link, and the app keeps all three
 * (Project_Manag/Docs/Investigation/Downloads/install_Experience.md).
 */
enum class License(private val shortWords: () -> String, val long: String, val address: String) {
    TanzilTranslation(
        { DownloadsKindsText.licenceTanzil },
        "Tanzil provides its translations for non-commercial purposes only. Otherwise permission must be obtained from the translator or the publisher. " +
            "If more than three of the translations are used in an application, Tanzil asks for a link back to its translations page. " +
            "Each translation also has its own rights-holder, whom Tanzil does not replace. The text of a translation is shown exactly as published and is never changed.",
        "tanzil.net/trans",
    ),
    QuranEnc(
        // The usage policy of the association behind it: Quran_Resources, External/Providers/Collections/islamic_Content_Association.md.
        { DownloadsKindsText.licenceQuranEnc },
        "QuranEnc.com lets everyone use its translations free of charge. It asks that nothing is changed, that the source and the translator are named, that the version is shown and that a newer version is taken over. " +
            "The translation and its explanations are shown exactly as published and are never changed.",
        "quranenc.com",
    ),
    IslamHouse(
        // The same association and the same policy as QuranEnc: Quran_Resources, External/Spoken_Translations/makers_And_Licences.md.
        { DownloadsKindsText.licenceIslamHouse },
        "IslamHouse.com lets everyone use and share its material free of charge. It asks that nothing is changed and that the source is named. " +
            "The recordings are downloaded directly from it and are never changed.",
        "islamhouse.com",
    ),
    TanzilText(
        { DownloadsKindsText.licenceTanzilText },
        "Tanzil's Quran text is under Creative Commons Attribution 3.0. Verbatim copies may be copied and distributed, and changing the text is not allowed. " +
            "It can be used in any application when Tanzil is clearly named as the source, a link to tanzil.net is made and the copyright notice stays in every copy. " +
            "The text is shown exactly as published and is never changed.",
        "tanzil.net/docs/text_license",
    ),
    Recitation(
        // We say where it comes from and nothing on whose it is (owner, 2026-12-02): we are not the ones who decide that.
        { DownloadsKindsText.licenceIslamicNetwork },
        "The Islamic Network offers its recitations freely to stream, embed and download, and asks apps to keep the files on the phone, as this app does.",
        "alquran.cloud/terms-and-conditions",
    ),
    MP3Quran(
        { DownloadsKindsText.licenceMp3Quran },
        "MP3Quran.net lets visitors and developers copy its material and use its links. The recordings and their ayah times are downloaded directly from it and checked against the files we know. Times that do not fit a recording are never used to follow along.",
        "mp3quran.net/eng/privacy",
    ),
    AlAdhan(
        // Direct delivery, with no hosting or editing of the recording by Tatmain.
        { DownloadsKindsText.licenceAlAdhan },
        "Tatmain downloads this recording directly from AlAdhan and keeps it unchanged on your phone. The rights remain with the recording’s owners.",
        "aladhan.com/download-adhans",
    ),
    ReciterFaces(
        // We name where each face comes from and take one out on request (owner, 2026-12-02); none of them carries a licence.
        { DownloadsKindsText.licenceFaces },
        "These faces are taken from the reciter's own account, his mosque's page or the Bayaan app, and none of them carries a licence. Each one names its source under Thanks, and is delivered from our own server, cut to a square around the face. A reciter, his family or the owner of a picture who asks gets it taken out.",
        "assets.tatmain.javedab.com",
    ),
    PlayerArtwork(
        { DownloadsKindsText.licenceIllustrated },
        "Made for Tatmain with OpenAI image generation. Each scene includes portrait and wide artwork for the adhan player.",
        "assets.tatmain.javedab.com",
    ),
    OurDrawings(
        { DownloadsKindsText.licenceDrawn },
        "This drawing is our own, made for this app and delivered from our own server. The app paints and lights it on the phone.",
        "assets.tatmain.javedab.com",
    ),
    Photographs(
        { DownloadsKindsText.licencePhotographs },
        "These reviewed photographs are delivered from our own service. Each photograph retains its original licence and photographer credit. The picture's credits describe resizing, cropping or format conversion, and link to its original source and exact licence. No endorsement is implied.",
        "commons.wikimedia.org",
    ),
    OpenFont(
        { DownloadsKindsText.licenceFonts },
        "These unchanged fonts may be used, embedded and redistributed with their copyright and SIL Open Font License notices. " +
            "The fonts cannot be sold by themselves. Modified versions must follow the reserved-name conditions and keep this licence. " +
            "Each download includes the original OFL.txt with its authors' copyright notice.",
        "openfontlicense.org/open-font-license-official-text/",
    ),
    CC0({ "CC0 1.0" }, "The author dedicated this recording to the public domain under CC0 1.0. We distribute the original unchanged and credit its author and source without implying endorsement.", "creativecommons.org/publicdomain/zero/1.0/"),
    CCBySa({ "Creative Commons Attribution-ShareAlike 4.0" }, "This recording is distributed unchanged under CC BY-SA 4.0, with its author's name, source and licence link. Adaptations must follow the same or a compatible licence. No endorsement is implied.", "creativecommons.org/licenses/by-sa/4.0/"),
    CCBy({ "Creative Commons Attribution 3.0" }, "This recording is distributed unchanged under CC BY 3.0, with its author's name, source and licence link. No endorsement is implied.", "creativecommons.org/licenses/by/3.0/");

    val short: String get() = shortWords()
}
