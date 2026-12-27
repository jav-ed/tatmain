package com.example.quran.core.audio.faces

import com.example.quran.core.audio.PictureCredit
import com.example.quran.core.audio.Reciters
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.language.words.PlayerQueueText
import com.example.quran.core.language.words.SharedCountsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * One picture per reciter that we host ourselves, publicly, so the reciter lists show a face instead of a mark (owner, 2026-12-02: one picture per reciter, hosted
 * by us, a take-down on request). Quran_Resources picks and makes them (`Code/Reciters/Pictures/Faces/faces.py`), Quran_Resources uploads them to g12 (`Code/Static_Hosting/`).
 * The list of faces is read from the server, not shipped in the app, so a face that is taken down leaves every phone without an app update ([ReciterFaceFiles]).
 * All faces are one small pack that the app fetches by itself once; the reader sees it in Downloads and can remove it there ([ReciterFacesUpdate]).
 */
object ReciterFaces {
    const val PACK_ID = "faces"

    // The faces have an address of their own; the other app files are public under /objects/ on tatmain.javedab.com (Quran_Resources, Decisions/object_Access.md).
    const val ORIGIN = "https://assets.tatmain.javedab.com"
    const val LIST_URL = "$ORIGIN/reciters/faces/manifest.json"
    const val FOLDER = "Pictures/Reciters/Faces"

    // The list is about 32 KB for 77 faces; the guess only sizes the progress and bounds the answer (eight times this, see FetchRequest.limitBytes).
    const val LIST_SIZE_GUESS = 64_000L
    private const val SCHEMA = 1
    private val FILE_NAME = Regex("[a-f0-9]{12}\\.webp")
    private val json = Json { ignoreUnknownKeys = false }

    @Serializable
    class FaceList(val schema: Int, @SerialName("made_utc") val madeUtc: String, val faces: List<Face>)

    /** One face: [file] is named by the first twelve hex digits of its [sha256]; [credit] names who published it and [page] where. */
    @Serializable
    class Face(val reciter: String, val file: String, val sha256: String, val bytes: Long, val credit: String, val page: String, val licence: String, val changes: String)

    /** The list as the server sends it, checked whole: a list the app cannot trust is refused, never used in part. */
    fun parse(text: String): FaceList {
        val list = json.decodeFromString<FaceList>(text)
        require(list.schema == SCHEMA) { "The list of faces has schema ${list.schema}, this app reads $SCHEMA" }
        require(list.faces.isNotEmpty()) { "The list of faces is empty" }
        require(list.faces.map { it.reciter }.distinct().size == list.faces.size) { "The list of faces names a reciter twice" }
        list.faces.forEach { face ->
            require(FILE_NAME.matches(face.file) && face.file == face.sha256.take(FINGERPRINT) + ".webp") { "A face is not named by its fingerprint: ${face.file}" }
            require(face.sha256.length == SHA256_HEX && face.bytes > 0) { "A face has no exact identity: ${face.file}" }
            require(face.page.startsWith("https://") && face.credit.isNotBlank() && face.licence.isNotBlank() && face.changes.isNotBlank()) { "A face names no source: ${face.file}" }
            // The face of a voice that is not offered (Reciters.isWithdrawn) stays in the hosted list and is left out below; every other face must name a reciter we know.
            if (!Reciters.isWithdrawn(face.reciter)) Reciters.byId(Reciters.currentId(face.reciter))
        }
        return FaceList(list.schema, list.madeUtc, list.faces.filterNot { Reciters.isWithdrawn(it.reciter) })
    }

    /** The credits of the faces, beside the bundled pictures and the gallery in [com.example.quran.core.audio.ReciterPictures]. */
    fun credits(list: FaceList): List<PictureCredit> = list.faces.map { face ->
        PictureCredit(Reciters.currentId(face.reciter), face.file, face.licence, "", face.credit, face.page, face.sha256, face.bytes, "$PATH/${face.file}", face.changes)
    }

    fun pathOf(file: String): String = "$FOLDER/$file"

    /** All faces as one pack. The Presidency of the two Holy Mosques is an Islamic institution and gets the du'a; everyone else is thanked plainly (Brand/thanks_And_Dua.md). */
    fun pack(list: FaceList): DownloadPack {
        val (mosques, others) = list.faces.map { it.credit.substringBefore(',') }.distinct().partition { it == DataProvider.TwoHolyMosques.displayName }
        return DownloadPack(
            id = PACK_ID, kind = AssetKind.Picture, titleWords = { PlayerQueueText.faces },
            detailWords = { SharedCountsText.photographs(list.faces.size) },
            provider = DataProvider.ReciterFaces, license = License.ReciterFaces,
            files = list.faces.map { PackFile("$ORIGIN/$PATH/${it.file}", pathOf(it.file), it.sha256, it.bytes) },
            thanked = others.ifEmpty { listOf(DataProvider.ReciterFaces.displayName) },
            alsoFrom = if (mosques.isNotEmpty()) DataProvider.TwoHolyMosques else null,
        )
    }

    /** Where the faces sit below the address, the same in the list and on the phone's credit. */
    private const val PATH = "reciters/faces"
    private const val FINGERPRINT = 12
    private const val SHA256_HEX = 64
}
