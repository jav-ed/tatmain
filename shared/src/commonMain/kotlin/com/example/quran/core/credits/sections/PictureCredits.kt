package com.example.quran.core.credits.sections

import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.audio.Reciters
import com.example.quran.core.credits.CreditEntry
import com.example.quran.core.credits.CreditSection
import com.example.quran.core.credits.creditProviderId
import com.example.quran.core.credits.photographerId

/** Attribution comes from the imported manifest, never a second manually maintained photographer/licence list. */
internal fun pictureCredits(all: Collection<PictureCredit>): CreditSection? {
    val pictures = all.filterNot { it.isFace }
    if (pictures.isEmpty()) return null
    return CreditSection(
        "reciter-pictures", "The pictures of the reciters",
        pictures.map { picture -> CreditEntry(
            id = "picture:${picture.reciterId}:${picture.file}", name = Reciters.byId(picture.reciterId).name, providerId = picture.photographerId(),
            facts = listOf("Photograph by ${picture.author}"), picture = picture,
        ) },
        intro = "The photographs are from Wikimedia Commons. Each one keeps its own photographer, source, licence and change notice. A reciter who does not want his picture here gets it taken out.",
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
        "reciter-faces", "The faces of the reciters",
        faces.sortedBy { Reciters.byId(it.reciterId).name }.map { face -> CreditEntry(
            id = "face:${face.reciterId}", name = Reciters.byId(face.reciterId).name, providerId = face.creditProviderId(),
            facts = listOf("From ${face.author}", face.changes), picture = face,
        ) },
        intro = "Each face is taken from the page named beside it: the reciter's own account, his mosque's page or the Bayaan app. None of them carries a licence. A reciter, his family or the owner of a picture who asks gets it taken out.",
        address = "assets.tatmain.javedab.com",
    )
}
