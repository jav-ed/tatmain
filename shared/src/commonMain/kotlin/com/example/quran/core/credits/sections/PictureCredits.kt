package com.example.quran.core.credits.sections

import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.audio.Reciters
import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.credits.creditProviderId
import com.example.quran.core.credits.photographerId
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.language.words.SettingsAboutThanksText

/** Attribution comes from the imported manifest, never a second manually maintained photographer/licence list. */
internal fun pictureCredits(all: Collection<PictureCredit>): CreditSection? {
    val pictures = all.filterNot { it.isFace }
    if (pictures.isEmpty()) return null
    return CreditSection(
        "reciter-pictures", SettingsAboutThanksText.pictures,
        pictures.map { picture -> CreditEntry(
            id = "picture:${picture.reciterId}:${picture.file}", name = Reciters.byId(picture.reciterId).name, providerId = picture.photographerId(),
            facts = listOf(PlayerRecitersText.photographer(picture.author)), picture = picture,
        ) },
        intro = SettingsAboutThanksText.picturesHow,
        address = "commons.wikimedia.org",
    )
}

/** A hosted face of a reciter ([com.example.quran.core.audio.faces.ReciterFaces]): it names who published it and where, and carries no licence. */
internal val PictureCredit.isFace: Boolean get() = objectPath?.startsWith("reciters/faces/") == true

/** The faces of the reciters, each with the page it was taken from (owner, 2026-12-02: we name the source and take a face out on request). */
internal fun faceCredits(all: Collection<PictureCredit>): CreditSection? {
    val faces = all.filter { it.isFace }
    if (faces.isEmpty()) return null
    return CreditSection(
        "reciter-faces", SettingsAboutThanksText.faces,
        faces.sortedBy { Reciters.byId(it.reciterId).name }.map { face -> CreditEntry(
            id = "face:${face.reciterId}", name = Reciters.byId(face.reciterId).name, providerId = face.creditProviderId(),
            facts = listOf(SettingsAboutThanksText.fromAuthor(face.author), face.changes), picture = face,
        ) },
        intro = SettingsAboutThanksText.facesHow,
        address = "assets.tatmain.javedab.com",
    )
}
