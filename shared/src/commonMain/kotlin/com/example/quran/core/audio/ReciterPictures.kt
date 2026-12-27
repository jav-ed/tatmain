package com.example.quran.core.audio

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import com.example.quran.core.language.words.SharedCountsText
import com.example.quran.resources.Res
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlinx.serialization.Serializable
import com.example.quran.core.download.install.DownloadStore
import com.example.quran.core.download.ownOrigin
import com.example.quran.core.download.model.AssetKind
import com.example.quran.core.download.model.DataProvider
import com.example.quran.core.download.model.DownloadPack
import com.example.quran.core.download.model.License
import com.example.quran.core.download.model.PackFile
import com.example.quran.core.audio.faces.ReciterFaceFiles
import com.example.quran.core.audio.faces.ReciterFaces
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Who made the picture of a reciter and under what terms, as recorded by the portrait importer.
 * [file] is the name of the picture in the app's resources. [licenceUrl] is empty for a picture in the public domain.
 */
@Serializable
data class PictureCredit(
    val reciterId: String, val file: String, val licence: String, val licenceUrl: String, val author: String, val page: String,
    val sha256: String? = null, val bytes: Long = 0, val objectPath: String? = null,
    val changes: String = "Cropped to a square, resized and converted to WebP; shared under the original licence.",
) {
    val optional: Boolean get() = objectPath != null
}

/**
 * The pictures of reciters the app holds, by the id of the reciter. A reciter without one is shown by its mark instead (see `ReciterPortrait`). The list
 * is the file `credits.txt` that the build imports with the pictures, one line per picture, fields split by a bar:
 * `reciter id|file|licence|licence address|author|address of the page of the picture`.
 */
class ReciterPictures(
    primary: Map<String, PictureCredit>,
    additional: List<PictureCredit> = emptyList(),
    private val store: DownloadStore? = null,
    private val origin: String? = null,
    val loaded: Boolean = true,
    faceList: ReciterFaces.FaceList? = null,
) {
    /** The hosted face of each reciter who has no bundled picture ([ReciterFaces]): all of them come in one pack, not one pack per reciter. */
    val faces: List<PictureCredit> = faceList?.let(ReciterFaces::credits).orEmpty()
    private val facesPack: DownloadPack? = faceList?.let(ReciterFaces::pack)
    val allCredits: List<PictureCredit> = primary.values.toList() + additional + faces

    // The pictures held for each reciter. Packs and checks use only these, so a picture shared below is fetched, checked and credited once.
    private val held: Map<String, List<PictureCredit>> = allCredits.groupBy { it.reciterId }

    /** The pictures each voice shows: its own, or those of the same man's other voice ([Reciter.samePersonAs]); a shared credit keeps the id it was held for. */
    val galleries: Map<String, List<PictureCredit>> = held + Reciters.all.mapNotNull { voice ->
        val person = voice.samePersonAs ?: return@mapNotNull null
        Reciters.byId(person)
        held[person]?.let { voice.id to it }
    }
    val credits: Map<String, PictureCredit> = galleries.mapValues { it.value.first() }
    val changes: StateFlow<Long> = store?.availabilityChanges ?: MutableStateFlow(0L)
    val packs: List<DownloadPack> = held.mapNotNull { (id, images) ->
        val extra = images.filter { it.optional && it !in faces }
        if (extra.isEmpty()) null else DownloadPack(
            id = "portraits:$id", kind = AssetKind.Picture, titleWords = { Reciters.byId(id).name },
            detailWords = { SharedCountsText.photographs(extra.size) },
            provider = DataProvider.Commons, license = License.Photographs,
            files = extra.map { credit ->
                val host = checkNotNull(origin) { "Optional portrait ${credit.file} needs our configured HTTPS origin" }
                require(host.startsWith("https://") && !host.endsWith('/')) { "Invalid portrait publication origin: $host" }
                PackFile("$host/${credit.objectPath}", "Pictures/Reciters/${credit.file}", checkNotNull(credit.sha256), credit.bytes)
            },
            thanked = (listOf(DataProvider.Commons.displayName) + extra.map { it.author }).distinct(),
        )
    } + listOfNotNull(facesPack)

    init {
        require(held.values.all { it.size in 1..5 }) { "A reciter may have at most five reviewed photographs" }
        require(allCredits.map { it.file }.distinct().size == allCredits.size) { "Photograph catalogue repeats a file identity" }
        require(held.values.all { photos -> photos.map { it.page }.distinct().size == photos.size }) { "A reciter gallery repeats an original source page" }
        // A voice that shows the same man's pictures holds none of its own: two sets for one man would leave which one shows to chance.
        Reciters.all.filter { it.samePersonAs != null }.forEach { voice ->
            require(voice.id !in held) { "${voice.id} shows the pictures of ${voice.samePersonAs} and must hold none of its own" }
        }
    }

    fun packOf(reciterId: String): DownloadPack? = packs.firstOrNull { it.id == "portraits:$reciterId" }

    /** The pack that brings [credit]: the faces' one pack for a face, else the reciter's gallery. */
    fun packFor(credit: PictureCredit): DownloadPack? = if (credit in faces) facesPack else packOf(credit.reciterId)

    /** The picture of a reciter, decoded. A picture that cannot be read is broken data, so this stops. */
    suspend fun bitmap(credit: PictureCredit): ImageBitmap {
        require(credit in allCredits) { "Unregistered portrait requested: ${credit.file}" }
        if (!credit.optional) return Res.readBytes("$DIR/${credit.file}").decodeToImageBitmap()
        val storage = checkNotNull(store) { "No download storage for portrait ${credit.file}" }
        val pack = checkNotNull(packFor(credit)) { "Optional portrait has no download pack: ${credit.file}" }
        return storage.readVerified(pack, pack.files.single { it.path.endsWith("/${credit.file}") }).decodeToImageBitmap()
    }

    /** Unrequested optional photos are absent by design. Corrupt installed bytes still fail through readVerified. */
    suspend fun availableBitmap(credit: PictureCredit): ImageBitmap? {
        if (credit.optional && (store == null || !store.isReady(checkNotNull(packFor(credit))))) return null
        return bitmap(credit)
    }

    companion object {
        private const val DIR = "files/reciters"

        /** Before the list is read, a few milliseconds after launch, no reciter has a picture and every one shows its mark. */
        val None = ReciterPictures(emptyMap(), loaded = false)

        suspend fun load(store: DownloadStore? = null): ReciterPictures {
            val primary = parse(Res.readBytes("$DIR/credits.txt").decodeToString(throwOnInvalidSequence = true))
            val extra = Res.readBytes("$DIR/gallery.txt").decodeToString(throwOnInvalidSequence = true).lineSequence().filter(String::isNotEmpty).map { line ->
                val f = line.split('|')
                require(f.size == 10) { "Optional portrait credit needs ten fields: $line" }
                val credit = PictureCredit(Reciters.currentId(f[0]), f[1], f[2], f[3], f[4], f[5], f[6], f[7].toLong(), f[8], f[9])
                require(Regex("[a-z0-9-]+\\.webp").matches(credit.file) && Regex("[a-f0-9]{64}").matches(f[6]) && credit.bytes > 0) { "Malformed optional portrait identity: ${credit.file}" }
                require(credit.objectPath == "objects/${credit.sha256}/${credit.file}") { "Portrait address must be immutable: ${credit.file}" }
                require(credit.author.isNotBlank() && credit.licence.isNotBlank() && credit.page.startsWith("https://commons.wikimedia.org/") && credit.changes.isNotBlank()) { "Incomplete portrait attribution: ${credit.file}" }
                credit
            }.toList()
            // The faces are known once their list arrived from our server ([com.example.quran.viewmodel.ReciterFacesUpdate]); before that every such reciter shows his mark.
            // The pictures held, not the credits shown: those also name a voice that shares the same man's picture, which would count it twice.
            return ReciterPictures(primary.allCredits.associateBy { it.reciterId }, extra, store, ownOrigin(), faceList = store?.let { ReciterFaceFiles(it).current() })
        }

        fun parse(text: String): ReciterPictures {
            val credits = text.lines().filter { it.isNotEmpty() }.map { line ->
                val fields = line.split('|')
                require(fields.size == 6) { "A line of credits.txt has six fields split by bars, this one has ${fields.size}: $line" }
                val credit = PictureCredit(Reciters.currentId(fields[0]), fields[1], fields[2], fields[3], fields[4], fields[5])
                require(credit.file.endsWith(".webp")) { "The picture of ${credit.reciterId} is not a WebP file: ${credit.file}" }
                require(credit.licence.isNotBlank() && credit.author.isNotBlank()) { "The picture of ${credit.reciterId} names no licence or no author: $line" }
                require(credit.page.startsWith("https://")) { "The page of the picture of ${credit.reciterId} is not an https address: ${credit.page}" }
                credit
            }
            val duplicate = credits.groupBy { it.reciterId }.entries.firstOrNull { it.value.size > 1 }
            require(duplicate == null) { "credits.txt has two pictures for ${duplicate?.key}" }
            return ReciterPictures(credits.associateBy { it.reciterId })
        }
    }
}

/** The pictures of reciters for the screens under it, set once by the app after it reads the list. */
val LocalReciterPictures = staticCompositionLocalOf { ReciterPictures.None }
